package sanctuary.backend.care.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** une période peut garder une borne ouverte mais jamais être à l'envers */
class PeriodTest {

    private final Instant morning = Instant.parse("2026-10-18T08:00:00Z");
    private final Instant evening = Instant.parse("2026-10-18T20:00:00Z");

    @Test
    void acceptsOpenBounds() {
        assertThat(new Period(morning, null).to()).isNull();
        assertThat(new Period(null, evening).from()).isNull();
        assertThat(Period.ALL.from()).isNull();
    }

    @Test
    void acceptsABoundOnTheSameInstant() {
        assertThat(new Period(morning, morning).from()).isEqualTo(morning);
    }

    @Test
    void rejectsAnInvertedPeriod() {
        assertThatThrownBy(() -> new Period(evening, morning))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("à l'envers");
    }
}
