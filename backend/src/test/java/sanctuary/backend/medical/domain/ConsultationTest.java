package sanctuary.backend.medical.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** une consultation a un vétérinaire et un diagnostic */
class ConsultationTest {

    private final Instant at = Instant.parse("2026-10-18T09:00:00Z");

    @Test
    void keepsTheDiagnosisInTheWordsOfTheVeterinary() {
        Consultation consultation = new Consultation(UUID.randomUUID(), "dr-martin", "boiterie antérieure gauche",
                "à revoir dans une semaine", at);

        assertThat(consultation.veterinarian()).isEqualTo("dr-martin");
        assertThat(consultation.diagnosis()).isEqualTo("boiterie antérieure gauche");
        assertThat(consultation.notes()).isEqualTo("à revoir dans une semaine");
    }

    @Test
    void notesAreOptional() {
        Consultation consultation = new Consultation(UUID.randomUUID(), "dr-martin", "boiterie", "  ", at);

        assertThat(consultation.notes()).isNull();
    }

    @Test
    void needsAVeterinary() {
        assertThatThrownBy(() -> new Consultation(UUID.randomUUID(), " ", "boiterie", null, at))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("un vétérinaire");
        assertThatThrownBy(() -> new Consultation(UUID.randomUUID(), null, "boiterie", null, at))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void needsADiagnosis() {
        assertThatThrownBy(() -> new Consultation(UUID.randomUUID(), "dr-martin", "", null, at))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("un diagnostic");
        assertThatThrownBy(() -> new Consultation(UUID.randomUUID(), "dr-martin", null, null, at))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
