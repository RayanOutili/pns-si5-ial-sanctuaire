package sanctuary.backend.medical.api;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.SerializationFeature;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.medical.application.ManageTreatment;
import sanctuary.backend.medical.application.MedicalAnimals;
import sanctuary.backend.medical.application.RecordConsultation;
import sanctuary.backend.medical.application.ViewMedicalRecord;
import sanctuary.backend.medical.domain.Consultation;
import sanctuary.backend.medical.domain.FlaggedObservation;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;
import sanctuary.backend.medical.domain.Treatment;
import sanctuary.backend.registry.application.RegistryDirectory;

/** les réponses HTTP du dossier médical avec de vrais cas d'usage et un dépôt simulé */
class MedicalRecordControllerTest {

    private static final String DOSSIER = "/api/dossier-medical/animaux/nayla";

    private final MedicalRecordRepository records = mock(MedicalRecordRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final MedicalAnimals animals = new MedicalAnimals(registry);
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new MedicalRecordController(new ViewMedicalRecord(records, animals),
                    new RecordConsultation(records, animals), new ManageTreatment(records, animals)))
            // les dates en texte ISO comme le fait la configuration Jackson de Spring Boot
            .setMessageConverters(new MappingJackson2HttpMessageConverter(Jackson2ObjectMapperBuilder.json()
                    .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build()))
            .setControllerAdvice(new MedicalErrors())
            .build();
    private final MedicalRecord record = MedicalRecord.emptyFor("nayla");

    @BeforeEach
    void naylaIsKnown() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);
        when(records.load("nayla")).thenReturn(record);
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return api.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void showsTheWholeRecord() throws Exception {
        Instant now = Instant.parse("2026-10-18T10:00:00Z");
        Consultation consultation = record.addConsultation("dr-martin", "boiterie antérieure gauche", null,
                now.minusSeconds(3600), now);
        Treatment ongoing = record.startTreatment("dr-martin", "anti-inflammatoire", "5 mg", consultation.id(),
                LocalDate.of(2026, 10, 18), LocalDate.of(2026, 10, 23), now);
        Treatment done = record.startTreatment("dr-martin", "vermifuge", null, null, LocalDate.of(2026, 9, 1), null,
                now);
        record.closeTreatment(done.id(), "dr-martin", LocalDate.of(2026, 9, 3), now);
        record.attachObservation(new FlaggedObservation(UUID.randomUUID(), "camille", "Nayla boite et a peu mangé",
                now.minusSeconds(7200), "camille", now.minusSeconds(7100)), now);

        api.perform(get(DOSSIER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.animalId").value("nayla"))
                .andExpect(jsonPath("$.consultations[0].diagnosis").value("boiterie antérieure gauche"))
                .andExpect(jsonPath("$.activeTreatments[0].id").value(ongoing.id().toString()))
                .andExpect(jsonPath("$.activeTreatments[0].closed").value(false))
                .andExpect(jsonPath("$.finishedTreatments[0].id").value(done.id().toString()))
                .andExpect(jsonPath("$.finishedTreatments[0].endDate").value("2026-09-03"))
                .andExpect(jsonPath("$.flaggedObservations[0].text").value("Nayla boite et a peu mangé"))
                .andExpect(jsonPath("$.journal.length()").value(5));
    }

    @Test
    void showsAnEmptyRecordForAnAnimalWithoutHistory() throws Exception {
        api.perform(get(DOSSIER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consultations").isEmpty())
                .andExpect(jsonPath("$.journal").isEmpty());
    }

    @Test
    void answers404ForAnUnknownAnimal() throws Exception {
        api.perform(get("/api/dossier-medical/animaux/fantome"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erreur").value("animal inconnu fantome"));
    }

    @Test
    void createsAConsultationAndAnswers201() throws Exception {
        postJson(DOSSIER + "/consultations",
                "{\"veterinarian\":\"dr-martin\",\"diagnosis\":\"boiterie antérieure gauche\",\"notes\":\"à revoir\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.veterinarian").value("dr-martin"))
                .andExpect(jsonPath("$.diagnosis").value("boiterie antérieure gauche"));
    }

    @Test
    void answers400ForAConsultationWithoutDiagnosis() throws Exception {
        postJson(DOSSIER + "/consultations", "{\"veterinarian\":\"dr-martin\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value("une consultation a un diagnostic"));
    }

    @Test
    void answers400ForAConsultationWithoutVeterinary() throws Exception {
        postJson(DOSSIER + "/consultations", "{\"diagnosis\":\"boiterie\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value("une consultation a un vétérinaire"));
    }

    @Test
    void answers404WhenCreatingAConsultationForAnUnknownAnimal() throws Exception {
        postJson("/api/dossier-medical/animaux/fantome/consultations",
                "{\"veterinarian\":\"dr-martin\",\"diagnosis\":\"boiterie\"}")
                .andExpect(status().isNotFound());
    }

    @Test
    void answers400ForAMalformedBodyOrDate() throws Exception {
        postJson(DOSSIER + "/traitements",
                "{\"prescribedBy\":\"dr-martin\",\"name\":\"vermifuge\",\"startDate\":\"hier\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value(containsString("illisible")));
    }

    @Test
    void startsATreatmentAndAnswers201() throws Exception {
        postJson(DOSSIER + "/traitements", "{\"prescribedBy\":\"dr-martin\",\"name\":\"anti-inflammatoire\","
                + "\"dosage\":\"5 mg\",\"startDate\":\"2026-10-18\",\"plannedEndDate\":\"2026-10-23\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("anti-inflammatoire"))
                .andExpect(jsonPath("$.plannedEndDate").value("2026-10-23"))
                .andExpect(jsonPath("$.closed").value(false));
    }

    @Test
    void answers400ForATreatmentEndingBeforeItStarts() throws Exception {
        postJson(DOSSIER + "/traitements", "{\"prescribedBy\":\"dr-martin\",\"name\":\"anti-inflammatoire\","
                + "\"startDate\":\"2026-10-18\",\"plannedEndDate\":\"2026-10-10\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value("un traitement ne peut pas se terminer avant son début"));
    }

    @Test
    void answers400ForAConsultationOfAnotherRecord() throws Exception {
        postJson(DOSSIER + "/traitements", "{\"prescribedBy\":\"dr-martin\",\"name\":\"vermifuge\","
                + "\"consultationId\":\"" + UUID.randomUUID() + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value(containsString("pas dans ce dossier")));
    }

    @Test
    void closesATreatment() throws Exception {
        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, null,
                LocalDate.of(2026, 10, 18), null, Instant.now());

        postJson(DOSSIER + "/traitements/" + treatment.id() + "/cloture",
                "{\"by\":\"dr-durand\",\"endDate\":\"2026-10-22\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.closed").value(true))
                .andExpect(jsonPath("$.endDate").value("2026-10-22"))
                .andExpect(jsonPath("$.closedBy").value("dr-durand"));
    }

    @Test
    void answers409WhenClosingATreatmentTwice() throws Exception {
        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, null,
                LocalDate.of(2026, 10, 18), null, Instant.now());
        treatment.close("dr-martin", LocalDate.of(2026, 10, 20), Instant.now());

        postJson(DOSSIER + "/traitements/" + treatment.id() + "/cloture", "{\"by\":\"dr-durand\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erreur").value("le traitement est déjà clôturé"));
    }

    @Test
    void answers404WhenClosingAnUnknownTreatment() throws Exception {
        postJson(DOSSIER + "/traitements/" + UUID.randomUUID() + "/cloture", "{\"by\":\"dr-durand\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erreur").value(containsString("traitement inconnu")));
    }

    @Test
    void answers400WhenClosingBeforeTheStart() throws Exception {
        Treatment treatment = record.startTreatment("dr-martin", "anti-inflammatoire", null, null,
                LocalDate.of(2026, 10, 18), null, Instant.now());

        postJson(DOSSIER + "/traitements/" + treatment.id() + "/cloture",
                "{\"by\":\"dr-durand\",\"endDate\":\"2026-10-10\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void answers400ForATreatmentIdThatIsNotAnId() throws Exception {
        postJson(DOSSIER + "/traitements/pas-un-id/cloture", "{\"by\":\"dr-durand\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value(containsString("pas-un-id")));
    }

    @Test
    void answers409WhenSomeoneElseWroteInTheSameRecord() throws Exception {
        doThrow(new OptimisticLockingFailureException("version")).when(records).save(any());

        postJson(DOSSIER + "/consultations", "{\"veterinarian\":\"dr-martin\",\"diagnosis\":\"boiterie\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erreur").value(containsString("modifié par quelqu'un d'autre")));
    }

    @Test
    void showsTheJournalOfModifications() throws Exception {
        record.addConsultation("dr-martin", "boiterie", null, null, Instant.parse("2026-10-18T10:00:00Z"));

        api.perform(get(DOSSIER + "/journal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].by").value("dr-martin"))
                .andExpect(jsonPath("$[0].action").value("CONSULTATION_ADDED"))
                .andExpect(jsonPath("$[0].at").value("2026-10-18T10:00:00Z"));
    }
}
