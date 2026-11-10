package sanctuary.backend.monitoring.infrastructure.mqtt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import sanctuary.backend.monitoring.application.RecordTelemetryHeartbeat;

/** un battement valide est retenu et un message illisible est gardé sans compter comme signe de vie */
class HeartbeatMessageHandlerTest {

    private static final String TOPIC = "evenements/telemetrie/vie";

    private final RecordTelemetryHeartbeat record = mock(RecordTelemetryHeartbeat.class);
    private final RejectedMessageRepository rejects = mock(RejectedMessageRepository.class);
    private final HeartbeatMessageHandler handler;

    HeartbeatMessageHandlerTest() throws Exception {
        handler = new HeartbeatMessageHandler(record, rejects, new ObjectMapper());
    }

    @Test
    void recordsAValidHeartbeat() {
        handler.handle("{\"service\":\"telemetry\",\"sentAt\":\"2026-10-18T10:00:00.000Z\"}", TOPIC);

        verify(record).handle();
        verify(rejects, never()).save(any());
    }

    @Test
    void keepsAMessageThatIsNotJsonWithoutCountingIt() {
        handler.handle("pas du json", TOPIC);

        ArgumentCaptor<RejectedMessageEntity> saved = ArgumentCaptor.forClass(RejectedMessageEntity.class);
        verify(rejects).save(saved.capture());
        assertThat(saved.getValue().getReason()).isEqualTo("le message n'est pas du JSON");
        assertThat(saved.getValue().getTopic()).isEqualTo(TOPIC);
        verify(record, never()).handle();
    }

    @Test
    void keepsAMessageThatBreaksTheContractWithoutCountingIt() {
        handler.handle("{\"service\":\"telemetry\"}", TOPIC);

        ArgumentCaptor<RejectedMessageEntity> saved = ArgumentCaptor.forClass(RejectedMessageEntity.class);
        verify(rejects).save(saved.capture());
        assertThat(saved.getValue().getReason()).startsWith("contrat non respecté");
        verify(record, never()).handle();
    }
}
