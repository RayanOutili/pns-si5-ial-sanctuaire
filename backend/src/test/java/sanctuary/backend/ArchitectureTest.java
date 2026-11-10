package sanctuary.backend;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import sanctuary.backend.care.domain.ObservationFlagged;

/**
 * les règles du découpage vérifiées à chaque build pour qu'elles ne restent pas qu'un schéma
 * le registre est un sous-domaine support volontairement en couches simples donc il échappe aux règles hexagonales
 */
class ArchitectureTest {

    private static final String[] HEXAGONAL = {"sanctuary.backend.monitoring..", "sanctuary.backend.care..",
            "sanctuary.backend.medical.."};

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("sanctuary.backend");

    @Test
    void hexagonalDomainsKnowNeitherSpringNorTheDatabase() {
        noClasses().that().resideInAnyPackage(domainsOf(HEXAGONAL))
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..")
                .check(classes);
    }

    @Test
    void hexagonalDomainsDependOnNoOtherLayer() {
        noClasses().that().resideInAnyPackage(domainsOf(HEXAGONAL))
                .should().dependOnClassesThat().resideInAnyPackage("..application..", "..api..", "..infrastructure..")
                .check(classes);
    }

    @Test
    void useCasesIgnoreHowTheyAreCalledAndStored() {
        noClasses().that().resideInAnyPackage(layerOf(HEXAGONAL, "application"))
                .should().dependOnClassesThat().resideInAnyPackage("..api..", "..infrastructure..")
                .check(classes);
    }

    @Test
    void controllersGoThroughUseCases() {
        noClasses().that().resideInAnyPackage(layerOf(HEXAGONAL, "api"))
                .should().dependOnClassesThat().resideInAnyPackage("..infrastructure..")
                .check(classes);
    }

    // les autres contextes ne lisent le registre qu'à travers ses services exposés
    @Test
    void theRegistryIsReachedOnlyThroughItsApplicationServices() {
        noClasses().that().resideOutsideOfPackage("sanctuary.backend.registry..")
                .should().dependOnClassesThat().resideInAnyPackage("sanctuary.backend.registry.domain..",
                        "sanctuary.backend.registry.infrastructure..", "sanctuary.backend.registry.api..")
                .check(classes);
    }

    // le dossier médical ne connaît des soins que l'événement d'une observation signalée
    @Test
    void theMedicalRecordOnlyKnowsTheFlaggedObservationEvent() {
        noClasses().that().resideInAPackage("sanctuary.backend.medical..")
                .should().dependOnClassesThat(resideInAPackage("sanctuary.backend.care..")
                        .and(not(belongToAnyOf(ObservationFlagged.class))))
                .check(classes);
    }

    @Test
    void contextsHaveNoCycle() {
        slices().matching("sanctuary.backend.(*)..").should().beFreeOfCycles().check(classes);
    }

    private static String[] domainsOf(String[] contexts) {
        return layerOf(contexts, "domain");
    }

    private static String[] layerOf(String[] contexts, String layer) {
        String[] packages = new String[contexts.length];
        for (int i = 0; i < contexts.length; i++) {
            packages[i] = contexts[i].replace("..", "." + layer + "..");
        }
        return packages;
    }
}
