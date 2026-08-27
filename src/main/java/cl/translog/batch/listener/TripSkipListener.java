package cl.translog.batch.listener;

import cl.translog.batch.domain.Trip;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.SkipListener;
import org.springframework.stereotype.Component;

@Component
public class TripSkipListener
        implements SkipListener<Trip, Trip> {

    private static final Logger log =
            LoggerFactory.getLogger(TripSkipListener.class);

    @Override
    public void onSkipInRead(Throwable t) {
        log.error(
                "[SKIP-READ] {}",
                t.getMessage()
        );
    }

    @Override
    public void onSkipInProcess(
            Trip item,
            Throwable t) {

        log.error(
                "[SKIP-PROCESS] viaje={} motivo={}",
                item.getId(),
                t.getMessage()
        );
    }

    @Override
    public void onSkipInWrite(
            Trip item,
            Throwable t) {

        log.error(
                "[SKIP-WRITE] viaje={} motivo={}",
                item.getId(),
                t.getMessage()
        );
    }
}
