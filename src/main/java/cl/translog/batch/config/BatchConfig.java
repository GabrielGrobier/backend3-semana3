package cl.translog.batch.config;

import cl.translog.batch.domain.Trip;
import cl.translog.batch.exception.TemporaryTripException;
import cl.translog.batch.listener.JobCompletionListener;
import cl.translog.batch.listener.TripSkipListener;
import cl.translog.batch.partition.TripPartitioner;
import cl.translog.batch.policy.TripSkipPolicy;
import cl.translog.batch.processor.TripProcessor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.partition.support.TaskExecutorPartitionHandler;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.classify.BinaryExceptionClassifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.task.TaskExecutor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.backoff.BackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.RetryPolicy;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class BatchConfig {

    @Bean
    @StepScope
    public FlatFileItemReader<Trip> tripReader(
            @Value("#{stepExecutionContext['start']}") Integer start,
            @Value("#{stepExecutionContext['end']}") Integer end) {

        int safeStart = start == null ? 0 : start;
        int safeEnd = end == null ? 0 : end;

        return new FlatFileItemReaderBuilder<Trip>()
                .name("tripReader-" + safeStart + "-" + safeEnd)
                .resource(new ClassPathResource("input/viajes.csv"))
                .linesToSkip(1)
                .currentItemCount(safeStart)
                .maxItemCount(safeEnd - safeStart + 1)
                .delimited()
                .names(
                        "id",
                        "vehiculo",
                        "conductor",
                        "kilometros",
                        "minutos",
                        "combustible",
                        "estado"
                )
                .fieldSetMapper(fieldSet -> {

                    Trip trip = new Trip();

                    trip.setId(
                            fieldSet.readLong("id")
                    );

                    trip.setVehiculo(
                            fieldSet.readString("vehiculo")
                    );

                    trip.setConductor(
                            fieldSet.readString("conductor")
                    );

                    trip.setKilometros(
                            fieldSet.readDouble("kilometros")
                    );

                    trip.setMinutos(
                            fieldSet.readInt("minutos")
                    );

                    trip.setCombustible(
                            fieldSet.readDouble("combustible")
                    );

                    trip.setEstado(
                            fieldSet.readString("estado")
                    );

                    return trip;
                })
                .build();
    }

    @Bean
    public JdbcBatchItemWriter<Trip> tripWriter(
            DataSource dataSource) {

        return new JdbcBatchItemWriterBuilder<Trip>()
                .dataSource(dataSource)
                .sql("""
                        INSERT INTO trip_processed
                        (
                            id,
                            vehiculo,
                            conductor,
                            kilometros,
                            minutos,
                            combustible,
                            estado,
                            velocidad_promedio,
                            rendimiento_combustible
                        )
                        VALUES
                        (
                            :id,
                            :vehiculo,
                            :conductor,
                            :kilometros,
                            :minutos,
                            :combustible,
                            :estado,
                            :velocidadPromedio,
                            :rendimientoCombustible
                        )
                        ON CONFLICT (id)
                        DO UPDATE SET
                            vehiculo = EXCLUDED.vehiculo,
                            conductor = EXCLUDED.conductor,
                            kilometros = EXCLUDED.kilometros,
                            minutos = EXCLUDED.minutos,
                            combustible = EXCLUDED.combustible,
                            estado = EXCLUDED.estado,
                            velocidad_promedio =
                                EXCLUDED.velocidad_promedio,
                            rendimiento_combustible =
                                EXCLUDED.rendimiento_combustible
                        """)
                .beanMapped()
                .build();
    }

    @Bean
    public RetryPolicy retryPolicy() {

        Map<Class<? extends Throwable>, Boolean> exceptions =
                new HashMap<>();

        exceptions.put(
                TemporaryTripException.class,
                true
        );

        return new SimpleRetryPolicy(
                3,
                exceptions,
                true
        );
    }

    @Bean
    public BackOffPolicy backOffPolicy() {

        ExponentialBackOffPolicy policy =
                new ExponentialBackOffPolicy();

        policy.setInitialInterval(500);
        policy.setMultiplier(2);
        policy.setMaxInterval(4000);

        return policy;
    }

    @Bean
    public Step workerStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            FlatFileItemReader<Trip> tripReader,
            TripProcessor tripProcessor,
            JdbcBatchItemWriter<Trip> tripWriter,
            TripSkipPolicy tripSkipPolicy,
            TripSkipListener tripSkipListener,
            RetryPolicy retryPolicy,
            BackOffPolicy backOffPolicy,
            @Value("${app.chunk-size}") int chunkSize) {

        return new StepBuilder(
                "workerStep",
                jobRepository
        )
                .<Trip, Trip>chunk(
                        chunkSize,
                        transactionManager
                )
                .reader(tripReader)
                .processor(tripProcessor)
                .writer(tripWriter)
                .faultTolerant()
                .skipPolicy(tripSkipPolicy)
                .retryPolicy(retryPolicy)
                .backOffPolicy(backOffPolicy)
                .listener(tripSkipListener)
                .build();
    }

    @Bean
    public TaskExecutorPartitionHandler partitionHandler(
            Step workerStep,
            TaskExecutor taskExecutor,
            @Value("${app.grid-size}") int gridSize) {

        TaskExecutorPartitionHandler handler =
                new TaskExecutorPartitionHandler();

        handler.setStep(workerStep);
        handler.setTaskExecutor(taskExecutor);
        handler.setGridSize(gridSize);

        return handler;
    }

    @Bean
    public Step partitionStep(
            JobRepository jobRepository,
            TripPartitioner partitioner,
            TaskExecutorPartitionHandler partitionHandler) {

        return new StepBuilder(
                "partitionStep",
                jobRepository
        )
                .partitioner(
                        "workerStep",
                        partitioner
                )
                .partitionHandler(
                        partitionHandler
                )
                .build();
    }

    @Bean
    public Step reportStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            DataSource dataSource,
            @Value("${app.output-file}") String outputFile) {

        return new StepBuilder(
                "reportStep",
                jobRepository
        )
                .tasklet(
                        (contribution, chunkContext) -> {

                            JdbcTemplate jdbc =
                                    new JdbcTemplate(dataSource);

                            Map<String, Object> totals =
                                    jdbc.queryForMap("""
                                            SELECT
                                                COUNT(*) AS total_viajes,
                                                COALESCE(SUM(kilometros), 0)
                                                    AS total_kilometros,
                                                COALESCE(SUM(combustible), 0)
                                                    AS total_combustible,
                                                COALESCE(AVG(velocidad_promedio), 0)
                                                    AS promedio_velocidad
                                            FROM trip_processed
                                            """);

                            Path path =
                                    Paths.get(outputFile);

                            Path parent = path.getParent();

                            if (parent != null) {
                                Files.createDirectories(parent);
                            }

                            try (BufferedWriter writer =
                                         Files.newBufferedWriter(path)) {

                                writer.write(
                                        "total_viajes,total_kilometros,"
                                                + "total_combustible,"
                                                + "promedio_velocidad"
                                );

                                writer.newLine();

                                writer.write(
                                        totals.get("total_viajes")
                                                + ","
                                                + totals.get("total_kilometros")
                                                + ","
                                                + totals.get("total_combustible")
                                                + ","
                                                + totals.get("promedio_velocidad")
                                );

                                writer.newLine();
                            }

                            System.out.println(
                                    "Reporte generado en: "
                                            + path.toAbsolutePath()
                            );

                            return RepeatStatus.FINISHED;
                        },
                        transactionManager
                )
                .build();
    }

    @Bean
    public Job procesarViajesJob(
            JobRepository jobRepository,
            Step partitionStep,
            Step reportStep,
            JobCompletionListener listener) {

        return new JobBuilder(
                "procesarViajesJob",
                jobRepository
        )
                .listener(listener)
                .start(partitionStep)
                .next(reportStep)
                .build();
    }
}
