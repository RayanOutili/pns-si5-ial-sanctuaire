package sanctuary.backend.medical.api;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.medical.application.AddConsultation;
import sanctuary.backend.medical.application.AddTreatment;
import sanctuary.backend.medical.application.CloseTreatment;
import sanctuary.backend.medical.application.GetMedicalRecord;
import sanctuary.backend.medical.domain.Consultation;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.Treatment;

/** API REST pour le dossier médical des animaux */
@RestController
@RequestMapping("/api/dossier-medical/animaux")
public class MedicalRecordController {

    private final GetMedicalRecord getMedicalRecord;
    private final AddConsultation addConsultation;
    private final AddTreatment addTreatment;
    private final CloseTreatment closeTreatment;

    public MedicalRecordController(GetMedicalRecord getMedicalRecord, AddConsultation addConsultation,
                                   AddTreatment addTreatment, CloseTreatment closeTreatment) {
        this.getMedicalRecord = getMedicalRecord;
        this.addConsultation = addConsultation;
        this.addTreatment = addTreatment;
        this.closeTreatment = closeTreatment;
    }

    @GetMapping("/{animalId}")
    public MedicalRecordView get(@PathVariable String animalId) {
        MedicalRecord record = getMedicalRecord.handle(animalId);
        return MedicalRecordView.of(record);
    }

    @PostMapping("/{animalId}/consultations")
    @ResponseStatus(HttpStatus.CREATED)
    public ConsultationView addConsultation(@PathVariable String animalId, @RequestBody NewConsultation request) {
        Consultation c = addConsultation.handle(
                animalId,
                request.veterinarian(),
                request.diagnosis(),
                request.notes(),
                request.consultedAt()
        );
        return ConsultationView.of(c);
    }

    @PostMapping("/{animalId}/traitements")
    @ResponseStatus(HttpStatus.CREATED)
    public TreatmentView addTreatment(@PathVariable String animalId, @RequestBody NewTreatment request) {
        Treatment t = addTreatment.handle(
                animalId,
                request.prescribedBy(),
                request.name(),
                request.dosage(),
                request.consultationId(),
                request.startDate(),
                request.plannedEndDate()
        );
        return TreatmentView.of(t);
    }

    @PostMapping("/{animalId}/traitements/{treatmentId}/cloture")
    public TreatmentView closeTreatment(@PathVariable String animalId,
                                        @PathVariable UUID treatmentId,
                                        @RequestBody CloseTreatmentRequest request) {
        Treatment t = closeTreatment.handle(animalId, treatmentId, request.by(), request.endDate());
        return TreatmentView.of(t);
    }
}
