package sanctuary.backend.registry.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sanctuary.backend.registry.domain.KeeperAssignment;
import sanctuary.backend.registry.infrastructure.EnclosureRepository;
import sanctuary.backend.registry.infrastructure.KeeperAssignmentRepository;

/** l'affectation des soigneurs avec des dépôts simulés et sans Spring */
class AssignKeeperTest {

    private final LocalDate today = LocalDate.parse("2026-10-10");
    private final EnclosureRepository enclosures = mock(EnclosureRepository.class);
    private final KeeperAssignmentRepository assignments = mock(KeeperAssignmentRepository.class);
    private final AssignKeeper assignKeeper = new AssignKeeper(enclosures, assignments);

    @BeforeEach
    void setUp() {
        when(enclosures.existsById("bassin-loutres")).thenReturn(true);
        when(assignments.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void assignsAnEnclosureToAKeeper() {
        KeeperAssignment assignment = assignKeeper.assign("camille", "bassin-loutres", today);

        assertThat(assignment.isCurrent()).isTrue();
    }

    @Test
    void refusesTwiceTheSameEnclosure() {
        when(assignments.findByKeeperIdAndEnclosureIdAndEndDateIsNull("camille", "bassin-loutres"))
                .thenReturn(Optional.of(new KeeperAssignment("camille", "bassin-loutres", today)));

        assertThatThrownBy(() -> assignKeeper.assign("camille", "bassin-loutres", today)).hasMessageContaining("déjà");
    }

    @Test
    void refusesAnUnknownEnclosure() {
        assertThatThrownBy(() -> assignKeeper.assign("camille", "volière", today))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void endsTheCurrentAssignment() {
        KeeperAssignment current = new KeeperAssignment("camille", "bassin-loutres", today.minusDays(5));
        when(assignments.findByKeeperIdAndEnclosureIdAndEndDateIsNull("camille", "bassin-loutres"))
                .thenReturn(Optional.of(current));

        assignKeeper.unassign("camille", "bassin-loutres", today);

        assertThat(current.getEndDate()).isEqualTo(today);
    }
}
