package cl.translog.batch;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class TranslogBatchApplication {

    public static void main(String[] args) {
        SpringApplication.run(TranslogBatchApplication.class, args);
    }

    @Bean
    CommandLineRunner launchJob(JobLauncher jobLauncher, Job procesarViajesJob) {
        return args -> jobLauncher.run(
                procesarViajesJob,
                new JobParametersBuilder()
                        .addLong("time", System.currentTimeMillis())
                        .toJobParameters()
        );
    }
}
