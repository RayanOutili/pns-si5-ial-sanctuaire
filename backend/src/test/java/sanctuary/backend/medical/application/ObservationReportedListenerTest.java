package sanctuary.backend.medical.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import sanctuary.backend.care.domain.ObservationReported;
import sanctuary.backend.care.domain.ObservationType;
import sanctuary.backend.medical.domain.JournalAction;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;

class ObservationReportedListenerTest {

    private final MedicalRecordRepository repository = mock(MedicalRecordRepository.class);
    private final ObservationReportedListener listener = new ObservationReportedListener(repository);

    @Test
    void ignoresUnflaggedObservations() {
        ObservationReported event = new ObservationReported(
                UUID.randomUUID(),
                "nayla",
                "camille",
                ObservationType.OBSERVATION,
                "Nayla nage tranquillement",
                false,
                Instant.now()
        );

        listener.handleObservationReported(event);

        verify(repository, never()).save(any());
    }

    @Test
    void attachesFlaggedObservationToMedicalRecord() {
        UUID obsId = UUID.randomUUID();
        Instant now = Instant.now();
        ObservationReported event = new ObservationReported(
                obsId,
                "nayla",
                "camille",
                ObservationType.OBSERVATION,
                "Nayla a une boiterie",
                true,
                now
        );

        when(repository.findByAnimalId("nayla")).thenReturn(Optional.empty());

        listener.handleObservationReported(event);

        ArgumentCaptor<MedicalRecord> captor = ArgumentCaptor.forClass(MedicalRecord.class);
        verify(repository).save(captor.capture());

        MedicalRecord saved = captor.getValue();
        assertThat(saved.getAnimalId()).isEqualTo("nayla");
        assertThat(saved.getFlaggedObservations()).hasSize(1);
        assertThat(saved.getFlaggedObservations().get(0).getObservationId()).isEqualTo(obsId);
        assertThat(saved.getFlaggedObservations().get(0).getText()).isEqualTo("Nayla a une boiterie");

        assertThat(saved.getJournal()).hasSize(1);
        assertThat(saved.getJournal().get(0).getAction()).isEqualTo(JournalAction.OBSERVATION_ATTACHED);
        assertThat(saved.getJournal().get(0).getSummary()).isEqualTo("Nayla a une boiterie");
    }
}
