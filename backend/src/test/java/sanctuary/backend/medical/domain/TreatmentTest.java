package sanctuary.backend.medical.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** un traitement ne se termine pas avant son début et ne se clôt qu'une fois */
class TreatmentTest {

    private final LocalDate start = LocalDate.of(2026, 10, 18);
    private final Instant now = Instant.parse("2026-10-20T10:00:00Z");

    private Treatment antiInflammatory() {
        return Treatment.start("dr-martin", "anti-inflammatoire", "5 mg par jour", null, start, start.plusDays(5));
    }

    @Test
    void startsActiveWithItsPlannedEnd() {
        Treatment treatment = antiInflammatory();

        assertThat(treatment.isClosed()).isFalse();
        assertThat(treatment.plannedEndDate()).isEqualTo(start.plusDays(5));
        assertThat(treatment.endDate()).isNull();
    }

    @Test
    void canStartWithoutAPlannedEnd() {
        Treatment treatment = Treatment.start("dr-martin", "vermifuge", null, null, start, null);

        assertThat(treatment.plannedEndDate()).isNull();
        assertThat(treatment.dosage()).isNull();
    }

    @Test
    void cannotPlanAnEndBeforeTheStart() {
        assertThatThrownBy(() -> Treatment.start("dr-martin", "anti-inflammatoire", null, null, start,
                start.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("avant son début");
    }

    @Test
    void canEndOnTheDayItStarts() {
        Treatment treatment = Treatment.start("dr-martin", "injection", null, null, start, start);

        assertThat(treatment.plannedEndDate()).isEqualTo(start);
    }

    @Test
    void needsAVeterinaryANameAndAStart() {
        assertThatThrownBy(() -> Treatment.start(" ", "anti-inflammatoire", null, null, start, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("vétérinaire");
        assertThatThrownBy(() -> Treatment.start("dr-martin", "", null, null, start, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("nom");
        assertThatThrownBy(() -> Treatment.start("dr-martin", "anti-inflammatoire", null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("début");
    }

    @Test
    void closingRemembersWhoWhenAndTheRealEnd() {
        Treatment treatment = antiInflammatory();

        treatment.close("dr-martin", start.plusDays(3), now);

        assertThat(treatment.isClosed()).isTrue();
        assertThat(treatment.endDate()).isEqualTo(start.plusDays(3));
        assertThat(treatment.closedBy()).isEqualTo("dr-martin");
        assertThat(treatment.closedAt()).isEqualTo(now);
    }

    @Test
    void cannotBeClosedTwice() {
        Treatment treatment = antiInflammatory();
        treatment.close("dr-martin", start.plusDays(3), now);

        assertThatThrownBy(() -> treatment.close("dr-martin", start.plusDays(4), now))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà clôturé");
        assertThat(treatment.endDate()).isEqualTo(start.plusDays(3));
    }

    @Test
    void cannotBeClosedBeforeItsStart() {
        Treatment treatment = antiInflammatory();

        assertThatThrownBy(() -> treatment.close("dr-martin", start.minusDays(1), now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("avant son début");
        assertThat(treatment.isClosed()).isFalse();
    }

    @Test
    void closingNeedsSomeoneAndADate() {
        Treatment treatment = antiInflammatory();

        assertThatThrownBy(() -> treatment.close(" ", start, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("qui clôture");
        assertThatThrownBy(() -> treatment.close("dr-martin", null, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("date de fin");
        assertThat(treatment.isClosed()).isFalse();
    }
}
