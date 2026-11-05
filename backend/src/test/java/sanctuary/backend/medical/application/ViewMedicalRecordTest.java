package sanctuary.backend.medical.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;
import sanctuary.backend.registry.application.RegistryDirectory;

/** le dossier d'un animal connu existe toujours même vide et celui d'un inconnu est refusé */
class ViewMedicalRecordTest {

    private final MedicalRecordRepository records = mock(MedicalRecordRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final ViewMedicalRecord view = new ViewMedicalRecord(records, new MedicalAnimals(registry));

    @Test
    void returnsTheRecordOfAKnownAnimal() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);
        MedicalRecord record = MedicalRecord.emptyFor("nayla");
        when(records.load("nayla")).thenReturn(record);

        assertThat(view.of("nayla")).isSameAs(record);
    }

    @Test
    void refusesAnUnknownAnimalWithoutReadingTheRecords() {
        assertThatThrownBy(() -> view.of("fantome"))
                .isInstanceOf(NoSuchElementException.class).hasMessageContaining("animal inconnu fantome");
        verifyNoInteractions(records);
    }
}
