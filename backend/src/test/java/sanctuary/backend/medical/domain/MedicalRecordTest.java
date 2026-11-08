package sanctuary.backend.medical.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MedicalRecordTest {

    @Test
    void managesConsultationsAndTreatments() {
        MedicalRecord record = new MedicalRecord("nayla");
        assertThat(record.getAnimalId()).isEqualTo("nayla");
        assertThat(record.getConsultations()).isEmpty();
        assertThat(record.getTreatments()).isEmpty();
        assertThat(record.getJournal()).isEmpty();

        Consultation consultation = new Consultation("nayla", "lea", "Examen de routine", "Tout va bien");
        record.addConsultation(consultation);

        assertThat(record.getConsultations()).hasSize(1);
        assertThat(record.getConsultations().get(0).getDiagnosis()).isEqualTo("Examen de routine");
        assertThat(record.getJournal()).hasSize(1);
        assertThat(record.getJournal().get(0).getAction()).isEqualTo(JournalAction.CONSULTATION_ADDED);

        Treatment treatment = new Treatment("nayla", "lea", "Antibiotiques", "1 cp/jour", null,
                LocalDate.now(), LocalDate.now().plusDays(5));
        record.addTreatment(treatment);

        assertThat(record.getTreatments()).hasSize(1);
        assertThat(record.activeTreatments()).hasSize(1);
        assertThat(record.finishedTreatments()).isEmpty();
        assertThat(record.getJournal()).hasSize(2);
        assertThat(record.getJournal().get(1).getAction()).isEqualTo(JournalAction.TREATMENT_STARTED);

        record.closeTreatment(treatment.getId(), "lea", LocalDate.now());
        assertThat(record.activeTreatments()).isEmpty();
        assertThat(record.finishedTreatments()).hasSize(1);
        assertThat(record.getJournal()).hasSize(3);
        assertThat(record.getJournal().get(2).getAction()).isEqualTo(JournalAction.TREATMENT_CLOSED);
    }

    @Test
    void attachesFlaggedObservations() {
        MedicalRecord record = new MedicalRecord("nayla");
        FlaggedObservation obs = new FlaggedObservation(
                UUID.randomUUID(),
                "camille",
                "Nayla boite de la patte avant",
                Instant.now()
        );

        record.attachObservation(obs);

        assertThat(record.getFlaggedObservations()).hasSize(1);
        assertThat(record.getFlaggedObservations().get(0).getText()).contains("boite");
        assertThat(record.getJournal()).hasSize(1);
        assertThat(record.getJournal().get(0).getAction()).isEqualTo(JournalAction.OBSERVATION_ATTACHED);
    }
}
