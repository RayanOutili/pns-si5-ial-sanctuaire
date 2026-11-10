package sanctuary.backend.medical.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import sanctuary.backend.care.domain.ObservationFlagged;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;

/** l'événement des soins suffit à compléter le dossier sans lire les tables des soins */
class AttachFlaggedObservationTest {

    private final MedicalRecordRepository records = mock(MedicalRecordRepository.class);
    private final AttachFlaggedObservation attach = new AttachFlaggedObservation(records);
    private final ObservationFlagged event = new ObservationFlagged(UUID.randomUUID(), "nayla", "camille",
            "Nayla boite et a peu mangé", Instant.parse("2026-10-18T08:00:00Z"), "camille",
            Instant.parse("2026-10-18T08:01:00Z"));

    @Test
    void addsTheObservationToTheRecordOfTheAnimal() {
        MedicalRecord record = MedicalRecord.emptyFor("nayla");
        when(records.load("nayla")).thenReturn(record);

        attach.handle(event);

        assertThat(record.flaggedObservations()).singleElement().satisfies(observation -> {
            assertThat(observation.observationId()).isEqualTo(event.observationId());
            assertThat(observation.text()).isEqualTo("Nayla boite et a peu mangé");
            assertThat(observation.author()).isEqualTo("camille");
            assertThat(observation.observedAt()).isEqualTo(event.observedAt());
        });
        verify(records).save(record);
    }

    @Test
    void doesNotSaveAgainWhenTheEventArrivesTwice() {
        MedicalRecord record = MedicalRecord.emptyFor("nayla");
        when(records.load("nayla")).thenReturn(record);
        attach.handle(event);

        attach.handle(event);

        assertThat(record.flaggedObservations()).hasSize(1);
        verify(records).save(any());
    }

    @Test
    void savesNothingWhenTheRecordRefusesTheObservation() {
        MedicalRecord record = mock(MedicalRecord.class);
        when(records.load("nayla")).thenReturn(record);
        when(record.attachObservation(any(), any())).thenReturn(false);

        attach.handle(event);

        verify(records, never()).save(any());
    }
}
