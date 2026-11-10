package sanctuary.backend.monitoring.infrastructure.scheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;
import sanctuary.backend.monitoring.application.CheckSensorSilence;
import sanctuary.backend.monitoring.application.CheckTelemetrySilence;

/** la tâche planifiée lance les deux vérifications et survit à leurs pannes */
class SilenceWatchdogTest {

    private final CheckTelemetrySilence telemetry = mock(CheckTelemetrySilence.class);
    private final CheckSensorSilence sensors = mock(CheckSensorSilence.class);
    private final SilenceWatchdog watchdog = new SilenceWatchdog(telemetry, sensors);

    @Test
    void runsBothChecks() {
        watchdog.check();

        verify(telemetry).run();
        verify(sensors).run();
    }

    @Test
    void aFailingTelemetryCheckDoesNotPreventTheSensorCheck() {
        doThrow(new IllegalStateException("base indisponible")).when(telemetry).run();

        watchdog.check();

        verify(sensors).run();
    }

    @Test
    void aFailingSensorCheckDoesNotStopLaterPasses() {
        doThrow(new IllegalStateException("base indisponible")).when(sensors).run();

        watchdog.check();
        watchdog.check();

        verify(telemetry, times(2)).run();
        verify(sensors, times(2)).run();
    }

    @Test
    void isScheduledAndConfigurable() throws Exception {
        Method check = SilenceWatchdog.class.getMethod("check");

        Scheduled scheduled = check.getAnnotation(Scheduled.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.fixedDelayString()).contains("monitoring.silence.check-delay-ms");
    }
}
