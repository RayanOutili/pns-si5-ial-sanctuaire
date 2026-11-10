package sanctuary.backend.medical.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.medical.application.AddConsultation;
import sanctuary.backend.medical.application.AddTreatment;
import sanctuary.backend.medical.application.CloseTreatment;
import sanctuary.backend.medical.application.GetMedicalRecord;
import sanctuary.backend.medical.domain.Consultation;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.Treatment;

class MedicalRecordControllerTest {

    private final GetMedicalRecord getMedicalRecord = mock(GetMedicalRecord.class);
    private final AddConsultation addConsultation = mock(AddConsultation.class);
    private final AddTreatment addTreatment = mock(AddTreatment.class);
    private final CloseTreatment closeTreatment = mock(CloseTreatment.class);

    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new MedicalRecordController(getMedicalRecord, addConsultation, addTreatment, closeTreatment))
            .setControllerAdvice(new MedicalErrors())
            .build();

    @Test
    void returnsMedicalRecordForAnimal() throws Exception {
        MedicalRecord record = new MedicalRecord("nayla");
        Consultation c = new Consultation("nayla", "lea", "Consultation de contrôle");
        record.addConsultation(c);

        when(getMedicalRecord.handle("nayla")).thenReturn(record);

        api.perform(get("/api/dossier-medical/animaux/nayla"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.animalId").value("nayla"))
                .andExpect(jsonPath("$.consultations[0].diagnosis").value("Consultation de contrôle"))
                .andExpect(jsonPath("$.journal[0].action").value("CONSULTATION_ADDED"));
    }

    @Test
    void addsConsultationSuccessfully() throws Exception {
        Consultation c = new Consultation(UUID.randomUUID(), "nayla", "lea", "Boiterie", "Repos conseillé", Instant.now());
        when(addConsultation.handle(eq("nayla"), eq("lea"), eq("Boiterie"), eq("Repos conseillé"), any()))
                .thenReturn(c);

        api.perform(post("/api/dossier-medical/animaux/nayla/consultations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "veterinarian": "lea",
                                  "diagnosis": "Boiterie",
                                  "notes": "Repos conseillé"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.diagnosis").value("Boiterie"))
                .andExpect(jsonPath("$.veterinarian").value("lea"));
    }

    @Test
    void addsTreatmentSuccessfully() throws Exception {
        Treatment t = new Treatment("nayla", "lea", "Antibiotique", "1 cp/jour", null,
                LocalDate.now(), LocalDate.now().plusDays(5));
        when(addTreatment.handle(eq("nayla"), eq("lea"), eq("Antibiotique"), eq("1 cp/jour"), any(), any(), any()))
                .thenReturn(t);

        api.perform(post("/api/dossier-medical/animaux/nayla/traitements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prescribedBy": "lea",
                                  "name": "Antibiotique",
                                  "dosage": "1 cp/jour",
                                  "plannedEndDate": "2026-11-15"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Antibiotique"))
                .andExpect(jsonPath("$.closed").value(false));
    }

    @Test
    void closesTreatmentSuccessfully() throws Exception {
        UUID treatmentId = UUID.randomUUID();
        Treatment t = new Treatment("nayla", "lea", "Antibiotique", "1 cp/jour", null,
                LocalDate.now().minusDays(5), LocalDate.now());
        t.finishTreatment();

        when(closeTreatment.handle(eq("nayla"), eq(treatmentId), eq("lea"), any()))
                .thenReturn(t);

        api.perform(post("/api/dossier-medical/animaux/nayla/traitements/" + treatmentId + "/cloture")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "by": "lea",
                                  "endDate": "2026-11-08"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.closed").value(true));
    }
}
