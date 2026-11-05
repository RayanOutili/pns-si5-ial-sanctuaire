package sanctuary.backend.medical.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import sanctuary.backend.care.application.CareAnimals;
import sanctuary.backend.care.application.FlagObservation;
import sanctuary.backend.care.application.RecordObservation;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationRepository;
import sanctuary.backend.care.domain.Period;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;
import sanctuary.backend.registry.application.RegistryDirectory;

/**
 * le lien par événement entre les soins quotidiens et le dossier médical
 * un vrai contexte Spring avec les deux modules branchés sur des dépôts en mémoire
 * et un gestionnaire de transactions factice pour vérifier le moment où l'événement arrive
 */
@SpringJUnitConfig(ObservationFlaggedLinkTest.Wiring.class)
class ObservationFlaggedLinkTest {

    @Autowired
    RecordObservation recordObservation;
    @Autowired
    FlagObservation flagObservation;
    @Autowired
    TransactionTemplate transaction;
    @Autowired
    InMemoryObservations observations;
    @Autowired
    InMemoryMedicalRecords records;

    @BeforeEach
    void startClean() {
        observations.clear();
        records.clear();
    }

    @Test
    void aFlaggedObservationReachesTheMedicalRecordOfTheAnimal() {
        Observation observation = recordObservation.handle("nayla", "camille", "Nayla boite et a peu mangé", null,
                true);

        MedicalRecord record = records.load("nayla");
        assertThat(record.flaggedObservations()).singleElement().satisfies(flagged -> {
            assertThat(flagged.observationId()).isEqualTo(observation.id());
            assertThat(flagged.text()).isEqualTo("Nayla boite et a peu mangé");
            assertThat(flagged.author()).isEqualTo("camille");
        });
        assertThat(record.journal()).hasSize(1);
    }

    @Test
    void anObservationThatIsNotFlaggedStaysInTheCareContext() {
        recordObservation.handle("nayla", "camille", "Nayla a bien mangé", null, false);

        assertThat(observations.size()).isEqualTo(1);
        assertThat(records.load("nayla").flaggedObservations()).isEmpty();
    }

    @Test
    void flaggingLaterAlsoReachesTheMedicalRecord() {
        Observation observation = recordObservation.handle("nayla", "camille", "Nayla boite", null, false);

        flagObservation.handle(observation.id(), "alex");

        assertThat(records.load("nayla").flaggedObservations()).singleElement()
                .satisfies(flagged -> assertThat(flagged.flaggedBy()).isEqualTo("alex"));
    }

    @Test
    void theEventIsDeliveredOnlyOnceTheCareTransactionIsCommitted() {
        transaction.executeWithoutResult(status -> {
            recordObservation.handle("nayla", "camille", "Nayla boite", null, true);

            assertThat(records.load("nayla").flaggedObservations()).isEmpty();
        });

        assertThat(records.load("nayla").flaggedObservations()).hasSize(1);
    }

    @Test
    void aRolledBackObservationNeverReachesTheMedicalRecord() {
        transaction.executeWithoutResult(status -> {
            recordObservation.handle("nayla", "camille", "Nayla boite", null, true);
            status.setRollbackOnly();
        });

        assertThat(records.load("nayla").flaggedObservations()).isEmpty();
    }

    @Test
    void aFailureOfTheMedicalRecordDoesNotBreakTheKeeperRequest() {
        records.failOnSave = true;

        Observation observation = recordObservation.handle("nayla", "camille", "Nayla boite", null, true);

        assertThat(observations.findById(observation.id())).isPresent();
        assertThat(records.load("nayla").flaggedObservations()).isEmpty();
    }

    @Test
    void retriesWhenAVeterinaryWritesInTheSameRecordAtTheSameTime() {
        records.conflicts = 2;

        recordObservation.handle("nayla", "camille", "Nayla boite", null, true);

        assertThat(records.load("nayla").flaggedObservations()).hasSize(1);
    }

    @Test
    void givesUpAfterThreeConflictsWithoutBreakingTheKeeperRequest() {
        records.conflicts = 3;

        Observation observation = recordObservation.handle("nayla", "camille", "Nayla boite", null, true);

        assertThat(observations.findById(observation.id())).isPresent();
        assertThat(records.load("nayla").flaggedObservations()).isEmpty();
    }

    /** le câblage minimal des deux modules sans base ni serveur web */
    @Configuration
    @EnableTransactionManagement
    static class Wiring {

        @Bean
        PlatformTransactionManager transactionManager() {
            return new BookkeepingTransactionManager();
        }

        @Bean
        TransactionTemplate transactionTemplate(PlatformTransactionManager manager) {
            return new TransactionTemplate(manager);
        }

        @Bean
        RegistryDirectory registry() {
            RegistryDirectory registry = mock(RegistryDirectory.class);
            when(registry.subjectExists(anyString(), anyString())).thenReturn(true);
            return registry;
        }

        @Bean
        InMemoryObservations observations() {
            return new InMemoryObservations();
        }

        @Bean
        InMemoryMedicalRecords medicalRecords() {
            return new InMemoryMedicalRecords();
        }

        @Bean
        CareAnimals careAnimals(RegistryDirectory registry) {
            return new CareAnimals(registry);
        }

        @Bean
        RecordObservation recordObservation(InMemoryObservations observations, CareAnimals animals,
                                            org.springframework.context.ApplicationEventPublisher events) {
            return new RecordObservation(observations, animals, events);
        }

        @Bean
        FlagObservation flagObservation(InMemoryObservations observations,
                                        org.springframework.context.ApplicationEventPublisher events) {
            return new FlagObservation(observations, events);
        }

        @Bean
        AttachFlaggedObservation attachFlaggedObservation(InMemoryMedicalRecords records) {
            return new AttachFlaggedObservation(records);
        }

        @Bean
        ObservationFlaggedListener observationFlaggedListener(AttachFlaggedObservation attach) {
            return new ObservationFlaggedListener(attach);
        }
    }

    /** un gestionnaire qui ne touche à aucune base mais respecte les synchronisations de Spring */
    static class BookkeepingTransactionManager extends AbstractPlatformTransactionManager {

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected boolean isExistingTransaction(Object transaction) {
            return TransactionSynchronizationManager.isActualTransactionActive();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
        }

        @Override
        protected Object doSuspend(Object transaction) {
            return null;
        }

        @Override
        protected void doResume(Object transaction, Object suspendedResources) {
        }
    }

    static class InMemoryObservations implements ObservationRepository {

        private final Map<UUID, Observation> stored = new HashMap<>();

        @Override
        public Optional<Observation> findById(UUID id) {
            return Optional.ofNullable(stored.get(id));
        }

        @Override
        public java.util.List<Observation> findByAnimals(Set<String> animalIds, Period period) {
            return stored.values().stream().filter(o -> animalIds.contains(o.animalId())).toList();
        }

        @Override
        public void save(Observation observation) {
            stored.put(observation.id(), observation);
        }

        void clear() {
            stored.clear();
        }

        int size() {
            return stored.size();
        }
    }

    static class InMemoryMedicalRecords implements MedicalRecordRepository {

        private final Map<String, MedicalRecord> stored = new HashMap<>();
        boolean failOnSave;
        // nombre d'écritures qui échouent à cause d'un vétérinaire qui écrit en même temps
        int conflicts;

        @Override
        public MedicalRecord load(String animalId) {
            MedicalRecord kept = stored.get(animalId);
            if (kept == null) {
                return MedicalRecord.emptyFor(animalId);
            }
            // une copie comme le ferait la base sinon une écriture ratée resterait visible
            return new MedicalRecord(animalId, kept.allConsultations(), kept.allTreatments(),
                    kept.allFlaggedObservations(), kept.allJournal());
        }

        @Override
        public void save(MedicalRecord record) {
            if (conflicts > 0) {
                conflicts--;
                throw new OptimisticLockingFailureException("version");
            }
            if (failOnSave) {
                throw new IllegalStateException("base indisponible");
            }
            stored.put(record.animalId(), record);
        }

        void clear() {
            stored.clear();
            failOnSave = false;
            conflicts = 0;
        }
    }
}
