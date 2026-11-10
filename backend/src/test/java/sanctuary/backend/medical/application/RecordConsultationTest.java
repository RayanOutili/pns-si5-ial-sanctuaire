package sanctuary.backend.medical.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import sanctuary.backend.medical.domain.Consultation;
import sanctuary.backend.medical.domain.JournalAction;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;
import sanctuary.backend.registry.application.RegistryDirectory;

/** ajouter une consultation vérifie l'animal puis enregistre le dossier avec sa trace */
class RecordConsultationTest {

    private final MedicalRecordRepository records = mock(MedicalRecordRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final RecordConsultation recordConsultation =
            new RecordConsultation(records, new MedicalAnimals(registry));

    @Test
    void savesTheRecordWithTheConsultationAndItsTrace() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);
        when(records.load("nayla")).thenReturn(MedicalRecord.emptyFor("nayla"));

        Consultation consultation = recordConsultation.handle("nayla", "dr-martin", "boiterie antérieure gauche",
                null, null);

        ArgumentCaptor<MedicalRecord> saved = ArgumentCaptor.forClass(MedicalRecord.class);
        verify(records).save(saved.capture());
        assertThat(saved.getValue().consultations()).containsExactly(consultation);
        assertThat(saved.getValue().journal()).singleElement()
                .satisfies(entry -> assertThat(entry.action()).isEqualTo(JournalAction.CONSULTATION_ADDED));
    }

    @Test
    void refusesAnUnknownAnimal() {
        assertThatThrownBy(() -> recordConsultation.handle("fantome", "dr-martin", "boiterie", null, null))
                .isInstanceOf(NoSuchElementException.class).hasMessageContaining("animal inconnu fantome");
        verify(records, never()).save(any());
    }

    @Test
    void savesNothingWhenTheConsultationIsInvalid() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);
        when(records.load("nayla")).thenReturn(MedicalRecord.emptyFor("nayla"));

        assertThatThrownBy(() -> recordConsultation.handle("nayla", "dr-martin", " ", null, null))
                .isInstanceOf(IllegalArgumentException.class);
        verify(records, never()).save(any());
    }
}
