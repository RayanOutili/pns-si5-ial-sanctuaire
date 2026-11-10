package sanctuary.backend.care.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ObservationTest {

    @Test
    void recordsAnObservationSuccessfully() {
        Instant now = Instant.parse("2026-10-14T10:00:00Z");
        Observation obs = Observation.record("nayla", "camille", ObservationType.OBSERVATION,
                "Nayla nage bien", false, now);

        assertThat(obs.id()).isNotNull();
        assertThat(obs.animalId()).isEqualTo("nayla");
        assertThat(obs.keeperId()).isEqualTo("camille");
        assertThat(obs.type()).isEqualTo(ObservationType.OBSERVATION);
        assertThat(obs.content()).isEqualTo("Nayla nage bien");
        assertThat(obs.isFlagged()).isFalse();
        assertThat(obs.recordedAt()).isEqualTo(now);
    }

    @Test
    void rejectsEmptyAnimalId() {
        assertThatThrownBy(() -> Observation.record("", "camille", ObservationType.OBSERVATION, "note", false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("l'identifiant de l'animal est requis");
    }

    @Test
    void rejectsEmptyKeeperId() {
        assertThatThrownBy(() -> Observation.record("nayla", "   ", ObservationType.OBSERVATION, "note", false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("l'identifiant du soigneur est requis");
    }

    @Test
    void rejectsEmptyContent() {
        assertThatThrownBy(() -> Observation.record("nayla", "camille", ObservationType.OBSERVATION, "  ", false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("le contenu de l'observation ne peut pas être vide");
    }

    @Test
    void allowsFlaggingAndUnflagging() {
        Observation obs = Observation.record("nayla", "camille", ObservationType.MEAL, "A peu mangé", false);
        assertThat(obs.isFlagged()).isFalse();

        obs.flag();
        assertThat(obs.isFlagged()).isTrue();

        obs.unflag();
        assertThat(obs.isFlagged()).isFalse();
    }

    @Test
    void parsesObservationTypeFlexibly() {
        assertThat(ObservationType.fromString("repas")).isEqualTo(ObservationType.MEAL);
        assertThat(ObservationType.fromString("MEAL")).isEqualTo(ObservationType.MEAL);
        assertThat(ObservationType.fromString("Observation")).isEqualTo(ObservationType.OBSERVATION);
        assertThat(ObservationType.fromString("")).isEqualTo(ObservationType.OBSERVATION);
        assertThat(ObservationType.fromString(null)).isEqualTo(ObservationType.OBSERVATION);
    }
}
