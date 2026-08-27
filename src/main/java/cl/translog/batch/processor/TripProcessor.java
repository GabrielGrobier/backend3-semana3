package cl.translog.batch.processor;

import cl.translog.batch.domain.Trip;
import cl.translog.batch.exception.InvalidTripException;
import cl.translog.batch.exception.TemporaryTripException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TripProcessor implements ItemProcessor<Trip, Trip> {

    private static final Logger log =
            LoggerFactory.getLogger(TripProcessor.class);

    /*
     * Solo se usa para el laboratorio:
     * el viaje 7 fallará una vez y luego funcionará.
     * Esto permite observar Retry + Backoff.
     */
    private final Set<Long> temporaryFailures =
            ConcurrentHashMap.newKeySet();

    @Override
    public Trip process(Trip trip) {

        log.info(
                "[{}] Procesando viaje {}",
                Thread.currentThread().getName(),
                trip.getId()
        );

        if (trip.getId() == 7L
                && temporaryFailures.add(trip.getId())) {

            log.warn(
                    "[{}] Simulando error temporal para viaje {}",
                    Thread.currentThread().getName(),
                    trip.getId()
            );

            throw new TemporaryTripException(
                    "Servicio temporalmente no disponible para viaje "
                            + trip.getId()
            );
        }

        if (trip.getKilometros() == null
                || trip.getKilometros() <= 0) {

            throw new InvalidTripException(
                    "Kilometros invalidos para viaje "
                            + trip.getId()
            );
        }

        if (trip.getCombustible() == null
                || trip.getCombustible() <= 0) {

            throw new InvalidTripException(
                    "Combustible invalido para viaje "
                            + trip.getId()
            );
        }

        if (trip.getMinutos() == null
                || trip.getMinutos() <= 0) {

            throw new InvalidTripException(
                    "Duracion invalida para viaje "
                            + trip.getId()
            );
        }

        double horas = trip.getMinutos() / 60.0;

        trip.setVelocidadPromedio(
                trip.getKilometros() / horas
        );

        trip.setRendimientoCombustible(
                trip.getKilometros()
                        / trip.getCombustible()
        );

        return trip;
    }
}
