package sanctuary.backend.care.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** une observation s'écrit avec les mots du soigneur et se signale une seule fois */
class ObservationTest {

    private final Instant now = Instant.parse("2026-10-18T10:00:00Z");

    private Observation limping() {
        return Observation.write("nayla", "camille", "Nayla boite et a peu mangé", now.minusSeconds(60), now);
    }

    @Test
    void keepsTheWordsOfTheKeeper() {
        Observation observation = limping();

        assertThat(observation.text()).isEqualTo("Nayla boite et a peu mangé");
        assertThat(observation.author()).isEqualTo("camille");
        assertThat(observation.animalId()).isEqualTo("nayla");
        assertThat(observation.isFlagged()).isFalse();
    }

    @Test
    void needsAnAnimalAnAuthorAndSomeText() {
        assertThatThrownBy(() -> Observation.write(" ", "camille", "boite", now, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("animal");
        assertThatThrownBy(() -> Observation.write("nayla", null, "boite", now, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("qui écrit");
        assertThatThrownBy(() -> Observation.write("nayla", "camille", "  ", now, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("texte");
    }

    @Test
    void cannotBeDatedInTheFuture() {
        assertThatThrownBy(() -> Observation.write("nayla", "camille", "boite", now.plusSeconds(1), now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("futur");
    }

    @Test
    void flaggingAnnouncesTheEventWithEverythingTheMedicalRecordNeeds() {
        Observation observation = limping();
        Instant at = now.plusSeconds(5);

        ObservationFlagged event = observation.flag("camille", at);

        assertThat(observation.isFlagged()).isTrue();
        assertThat(observation.flaggedBy()).isEqualTo("camille");
        assertThat(observation.flaggedAt()).isEqualTo(at);
        assertThat(event).isEqualTo(new ObservationFlagged(observation.id(), "nayla", "camille",
                "Nayla boite et a peu mangé", now.minusSeconds(60), "camille", at));
    }

    @Test
    void canOnlyBeFlaggedOnce() {
        Observation observation = limping();
        observation.flag("camille", now);

        assertThatThrownBy(() -> observation.flag("alex", now))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà signalée");
    }

    @Test
    void flaggingNeedsSomeone() {
        Observation observation = limping();

        assertThatThrownBy(() -> observation.flag(" ", now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("qui signale");
        assertThat(observation.isFlagged()).isFalse();
    }
}
