package sanctuary.backend.medical.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import sanctuary.backend.medical.domain.JournalAction;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;
import sanctuary.backend.medical.domain.Treatment;
import sanctuary.backend.registry.application.RegistryDirectory;

/** prescrire puis clôturer un traitement passe par le dossier et laisse sa trace */
class ManageTreatmentTest {

    private final MedicalRecordRepository records = mock(MedicalRecordRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final ManageTreatment manageTreatment = new ManageTreatment(records, new MedicalAnimals(registry));
    private final MedicalRecord record = MedicalRecord.emptyFor("nayla");

    private void nayla() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);
        when(records.load("nayla")).thenReturn(record);
    }

    @Test
    void startsATreatmentToday() {
        nayla();

        Treatment treatment = manageTreatment.start("nayla", "dr-martin", "anti-inflammatoire", "5 mg", null, null,
                LocalDate.now().plusDays(5));

        assertThat(treatment.startDate()).isEqualTo(LocalDate.now());
        verify(records).save(record);
        assertThat(record.journal()).singleElement()
                .satisfies(entry -> assertThat(entry.action()).isEqualTo(JournalAction.TREATMENT_STARTED));
    }

    @Test
    void refusesATreatmentEndingBeforeItStarts() {
        nayla();
        LocalDate start = LocalDate.of(2026, 10, 18);

        assertThatThrownBy(() -> manageTreatment.start("nayla", "dr-martin", "anti-inflammatoire", null, null, start,
                start.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
        verify(records, never()).save(any());
    }

    @Test
    void closesATreatment() {
        nayla();
        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, null,
                LocalDate.of(2026, 10, 18), null, Instant.now());

        manageTreatment.close("nayla", treatment.id(), "dr-durand", LocalDate.of(2026, 10, 22));

        assertThat(treatment.isClosed()).isTrue();
        assertThat(treatment.closedBy()).isEqualTo("dr-durand");
        verify(records).save(record);
    }

    @Test
    void closingTwiceIsRefusedAndSavesNothingMore() {
        nayla();
        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, null,
                LocalDate.of(2026, 10, 18), null, Instant.now());
        manageTreatment.close("nayla", treatment.id(), "dr-durand", LocalDate.of(2026, 10, 22));

        assertThatThrownBy(() -> manageTreatment.close("nayla", treatment.id(), "dr-durand",
                LocalDate.of(2026, 10, 23)))
                .isInstanceOf(IllegalStateException.class);
        verify(records).save(record);
    }

    @Test
    void closingAnUnknownTreatmentIsRefused() {
        nayla();

        assertThatThrownBy(() -> manageTreatment.close("nayla", UUID.randomUUID(), "dr-durand", null))
                .isInstanceOf(NoSuchElementException.class);
        verify(records, never()).save(any());
    }

    @Test
    void refusesAnUnknownAnimal() {
        assertThatThrownBy(() -> manageTreatment.start("fantome", "dr-martin", "anti-inflammatoire", null, null,
                null, null))
                .isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> manageTreatment.close("fantome", UUID.randomUUID(), "dr-martin", null))
                .isInstanceOf(NoSuchElementException.class);
    }
}
