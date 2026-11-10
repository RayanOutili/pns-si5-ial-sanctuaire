package sanctuary.backend.medical.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** le dossier médical d'un animal et son journal des modifications */
class MedicalRecordTest {

    private final Instant t0 = Instant.parse("2026-10-18T09:00:00Z");
    private final LocalDate day = LocalDate.of(2026, 10, 18);
    private final MedicalRecord record = MedicalRecord.emptyFor("nayla");

    @Test
    void startsEmpty() {
        assertThat(record.animalId()).isEqualTo("nayla");
        assertThat(record.consultations()).isEmpty();
        assertThat(record.activeTreatments()).isEmpty();
        assertThat(record.finishedTreatments()).isEmpty();
        assertThat(record.flaggedObservations()).isEmpty();
        assertThat(record.journal()).isEmpty();
    }

    @Test
    void addingAConsultationLeavesATrace() {
        Consultation consultation = record.addConsultation("dr-martin", "boiterie antérieure gauche", null,
                t0.minusSeconds(600), t0);

        assertThat(record.consultations()).containsExactly(consultation);
        assertThat(record.journal()).singleElement().satisfies(entry -> {
            assertThat(entry.by()).isEqualTo("dr-martin");
            assertThat(entry.action()).isEqualTo(JournalAction.CONSULTATION_ADDED);
            assertThat(entry.targetId()).isEqualTo(consultation.id());
            assertThat(entry.summary()).contains("boiterie antérieure gauche");
            assertThat(entry.at()).isEqualTo(t0);
        });
    }

    @Test
    void aConsultationWithoutADateIsDatedNow() {
        Consultation consultation = record.addConsultation("dr-martin", "boiterie", null, null, t0);

        assertThat(consultation.consultedAt()).isEqualTo(t0);
    }

    @Test
    void aConsultationWithoutDiagnosisLeavesNoTrace() {
        assertThatThrownBy(() -> record.addConsultation("dr-martin", " ", null, null, t0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(record.consultations()).isEmpty();
        assertThat(record.journal()).isEmpty();
    }

    @Test
    void aConsultationCannotBeDatedInTheFuture() {
        assertThatThrownBy(() -> record.addConsultation("dr-martin", "boiterie", null, t0.plusSeconds(1), t0))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("futur");
    }

    @Test
    void startingATreatmentLeavesATrace() {
        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, null, day,
                day.plusDays(5), t0);

        assertThat(record.activeTreatments()).containsExactly(treatment);
        assertThat(record.journal()).singleElement().satisfies(entry -> {
            assertThat(entry.by()).isEqualTo("dr-martin");
            assertThat(entry.action()).isEqualTo(JournalAction.TREATMENT_STARTED);
            assertThat(entry.targetId()).isEqualTo(treatment.id());
        });
    }

    @Test
    void aTreatmentCanFollowAConsultationOfTheSameRecord() {
        Consultation consultation = record.addConsultation("dr-martin", "boiterie", null, null, t0);

        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, consultation.id(), day,
                null, t0);

        assertThat(treatment.consultationId()).isEqualTo(consultation.id());
    }

    @Test
    void aTreatmentCannotPointAtAConsultationOfAnotherRecord() {
        assertThatThrownBy(() -> record.startTreatment("dr-martin", "anti-inflammatoire", null, UUID.randomUUID(),
                day, null, t0))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("pas dans ce dossier");
        assertThat(record.journal()).isEmpty();
    }

    @Test
    void aTreatmentCannotEndBeforeItStartsAndLeavesNoTrace() {
        assertThatThrownBy(() -> record.startTreatment("dr-martin", "anti-inflammatoire", null, null, day,
                day.minusDays(1), t0))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("avant son début");

        assertThat(record.activeTreatments()).isEmpty();
        assertThat(record.journal()).isEmpty();
    }

    @Test
    void closingMovesTheTreatmentToTheFinishedOnesAndLeavesATrace() {
        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, null, day, null, t0);

        record.closeTreatment(treatment.id(), "dr-durand", day.plusDays(4), t0.plusSeconds(3600));

        assertThat(record.activeTreatments()).isEmpty();
        assertThat(record.finishedTreatments()).containsExactly(treatment);
        assertThat(record.journal()).hasSize(2);
        assertThat(record.journal().get(0).action()).isEqualTo(JournalAction.TREATMENT_CLOSED);
        assertThat(record.journal().get(0).by()).isEqualTo("dr-durand");
        assertThat(record.journal().get(0).at()).isEqualTo(t0.plusSeconds(3600));
    }

    @Test
    void closingTwiceFailsAndLeavesOnlyOneTrace() {
        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, null, day, null, t0);
        record.closeTreatment(treatment.id(), "dr-martin", day.plusDays(4), t0);

        assertThatThrownBy(() -> record.closeTreatment(treatment.id(), "dr-martin", day.plusDays(5), t0))
                .isInstanceOf(IllegalStateException.class);

        assertThat(record.journal()).extracting(JournalEntry::action)
                .containsOnlyOnce(JournalAction.TREATMENT_CLOSED);
    }

    @Test
    void closingAnUnknownTreatmentFails() {
        assertThatThrownBy(() -> record.closeTreatment(UUID.randomUUID(), "dr-martin", day, t0))
                .isInstanceOf(NoSuchElementException.class).hasMessageContaining("traitement inconnu");
    }

    @Test
    void closingBeforeTheStartLeavesNoTrace() {
        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, null, day, null, t0);

        assertThatThrownBy(() -> record.closeTreatment(treatment.id(), "dr-martin", day.minusDays(1), t0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(record.journal()).extracting(JournalEntry::action)
                .containsExactly(JournalAction.TREATMENT_STARTED);
    }

    @Test
    void attachesAFlaggedObservationAndTracesWhoFlaggedIt() {
        FlaggedObservation observation = flagged(UUID.randomUUID());

        boolean attached = record.attachObservation(observation, t0);

        assertThat(attached).isTrue();
        assertThat(record.flaggedObservations()).containsExactly(observation);
        assertThat(record.journal()).singleElement().satisfies(entry -> {
            assertThat(entry.by()).isEqualTo("camille");
            assertThat(entry.action()).isEqualTo(JournalAction.OBSERVATION_ATTACHED);
            assertThat(entry.targetId()).isEqualTo(observation.observationId());
        });
    }

    @Test
    void ignoresTheSameObservationReceivedTwice() {
        FlaggedObservation observation = flagged(UUID.randomUUID());
        record.attachObservation(observation, t0);

        boolean attachedAgain = record.attachObservation(observation, t0.plusSeconds(1));

        assertThat(attachedAgain).isFalse();
        assertThat(record.flaggedObservations()).hasSize(1);
        assertThat(record.journal()).hasSize(1);
    }

    @Test
    void listsTheNewestFirst() {
        Consultation older = record.addConsultation("dr-martin", "boiterie", null, t0.minusSeconds(86400), t0);
        Consultation newer = record.addConsultation("dr-martin", "contrôle", null, t0.minusSeconds(60), t0.plusSeconds(1));
        Treatment first = record.startTreatment("dr-martin", "anti-inflammatoire", null, null, day, null, t0.plusSeconds(2));
        Treatment second = record.startTreatment("dr-martin", "vermifuge", null, null, day.plusDays(1), null, t0.plusSeconds(3));

        assertThat(record.consultations()).containsExactly(newer, older);
        assertThat(record.activeTreatments()).containsExactly(second, first);
        assertThat(record.journal()).extracting(JournalEntry::at)
                .isSortedAccordingTo(java.util.Comparator.reverseOrder());
    }

    @Test
    void rebuildsFromWhatWasStored() {
        Consultation consultation = record.addConsultation("dr-martin", "boiterie", null, null, t0);
        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, consultation.id(), day,
                null, t0);

        MedicalRecord rebuilt = new MedicalRecord("nayla", record.allConsultations(), record.allTreatments(),
                record.allFlaggedObservations(), record.allJournal());

        assertThat(rebuilt.consultations()).containsExactly(consultation);
        assertThat(rebuilt.activeTreatments()).containsExactly(treatment);
        assertThat(rebuilt.journal()).hasSize(2);
    }

    private FlaggedObservation flagged(UUID id) {
        return new FlaggedObservation(id, "camille", "Nayla boite et a peu mangé", t0.minusSeconds(120), "camille",
                t0.minusSeconds(60));
    }
}
