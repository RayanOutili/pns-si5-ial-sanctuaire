package sanctuary.backend.monitoring.infrastructure.mqtt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import sanctuary.backend.monitoring.application.EvaluateMeasurement;
import sanctuary.backend.monitoring.application.RecordSensorActivity;
import sanctuary.backend.monitoring.application.ReportSuspectMeasurement;

/** un message illisible n'est plus seulement écrit dans les logs mais gardé en base */
class MeasurementMessageHandlerTest {

    private final EvaluateMeasurement evaluate = mock(EvaluateMeasurement.class);
    private final ReportSuspectMeasurement suspects = mock(ReportSuspectMeasurement.class);
    private final RecordSensorActivity activity = mock(RecordSensorActivity.class);
    private final RejectedMessageRepository rejects = mock(RejectedMessageRepository.class);
    private final MeasurementMessageHandler handler;

    MeasurementMessageHandlerTest() throws Exception {
        handler = new MeasurementMessageHandler(evaluate, suspects, activity, rejects, new ObjectMapper());
    }

    private RejectedMessageEntity savedReject() {
        ArgumentCaptor<RejectedMessageEntity> saved = ArgumentCaptor.forClass(RejectedMessageEntity.class);
        verify(rejects).save(saved.capture());
        return saved.getValue();
    }

    @Test
    void keepsAMessageThatIsNotJson() {
        handler.handle("pas du json", "evenements/mesures");

        assertThat(savedReject().getReason()).isEqualTo("le message n'est pas du JSON");
        verify(evaluate, never()).handle(any());
    }

    @Test
    void keepsAMessageThatBreaksTheContract() {
        handler.handle("{\"quantity\":\"water_temperature\"}", "evenements/mesures");

        RejectedMessageEntity reject = savedReject();
        assertThat(reject.getReason()).startsWith("contrat non respecté");
        assertThat(reject.getTopic()).isEqualTo("evenements/mesures");
        assertThat(reject.getPayload()).contains("water_temperature");
    }

    @Test
    void evaluatesAValidMeasurement() {
        handler.handle("{\"subject\":{\"type\":\"enclosure\",\"id\":\"bassin-loutres\"},\"quantity\":\"water_temperature\","
                + "\"value\":21.5,\"unit\":\"°C\",\"recordedAt\":\"2026-10-10T18:00:00Z\",\"deviceId\":\"t7\"}",
                "evenements/mesures");

        verify(evaluate).handle(any());
        verify(rejects, never()).save(any());
    }

    @Test
    void remembersWhichSensorSentAValidMeasurement() {
        handler.handle("{\"subject\":{\"type\":\"enclosure\",\"id\":\"bassin-loutres\"},\"quantity\":\"water_temperature\","
                + "\"value\":21.5,\"unit\":\"°C\",\"recordedAt\":\"2026-10-10T18:00:00Z\",\"deviceId\":\"t7\"}",
                "evenements/mesures");

        verify(activity).handle("t7");
    }

    @Test
    void aSuspectMeasurementAlsoProvesTheSensorIsAlive() {
        handler.handle("{\"subject\":{\"type\":\"enclosure\",\"id\":\"bassin-loutres\"},\"quantity\":\"water_temperature\","
                + "\"value\":150,\"unit\":\"°C\",\"recordedAt\":\"2026-10-10T18:00:00Z\",\"deviceId\":\"t7\","
                + "\"reason\":\"hors de la plage du capteur\"}", "evenements/mesures-suspectes");

        verify(activity).handle("t7");
        verify(suspects).handle(any(), eq("hors de la plage du capteur"));
    }

    @Test
    void anInvalidMessageDoesNotCountAsActivity() {
        handler.handle("{\"deviceId\":\"t7\"}", "evenements/mesures");

        verify(activity, never()).handle(any());
    }
}
