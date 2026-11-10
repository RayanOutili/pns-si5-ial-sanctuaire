package sanctuary.backend.medical.api;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.medical.application.ManageTreatment;
import sanctuary.backend.medical.application.RecordConsultation;
import sanctuary.backend.medical.application.ViewMedicalRecord;
import sanctuary.backend.medical.domain.Consultation;
import sanctuary.backend.medical.domain.FlaggedObservation;
import sanctuary.backend.medical.domain.JournalEntry;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.Treatment;

/**
 * le dossier médical d'un animal que le vétérinaire consulte et complète
 * pas d'authentification pour l'instant on l'ajoutera avec le module dédié
 */
@RestController
@RequestMapping("/api/dossier-medical/animaux/{animalId}")
class MedicalRecordController {

    private final ViewMedicalRecord viewMedicalRecord;
    private final RecordConsultation recordConsultation;
    private final ManageTreatment manageTreatment;

    MedicalRecordController(ViewMedicalRecord viewMedicalRecord, RecordConsultation recordConsultation,
                            ManageTreatment manageTreatment) {
        this.viewMedicalRecord = viewMedicalRecord;
        this.recordConsultation = recordConsultation;
        this.manageTreatment = manageTreatment;
    }

    @GetMapping
    RecordView get(@PathVariable String animalId) {
        return RecordView.of(viewMedicalRecord.of(animalId));
    }

    @GetMapping("/journal")
    List<JournalView> journal(@PathVariable String animalId) {
        return viewMedicalRecord.of(animalId).journal().stream().map(JournalView::of).toList();
    }

    @PostMapping("/consultations")
    @ResponseStatus(HttpStatus.CREATED)
    ConsultationView addConsultation(@PathVariable String animalId, @RequestBody NewConsultation request) {
        return ConsultationView.of(recordConsultation.handle(animalId, request.veterinarian(), request.diagnosis(),
                request.notes(), request.consultedAt()));
    }

    @PostMapping("/traitements")
    @ResponseStatus(HttpStatus.CREATED)
    TreatmentView startTreatment(@PathVariable String animalId, @RequestBody NewTreatment request) {
        return TreatmentView.of(manageTreatment.start(animalId, request.prescribedBy(), request.name(),
                request.dosage(), request.consultationId(), request.startDate(), request.plannedEndDate()));
    }

    @PostMapping("/traitements/{treatmentId}/cloture")
    TreatmentView closeTreatment(@PathVariable String animalId, @PathVariable UUID treatmentId,
                                 @RequestBody Closure request) {
        return TreatmentView.of(manageTreatment.close(animalId, treatmentId, request.by(), request.endDate()));
    }

    record NewConsultation(String veterinarian, String diagnosis, String notes, Instant consultedAt) {
    }

    record NewTreatment(String prescribedBy, String name, String dosage, UUID consultationId, LocalDate startDate,
                        LocalDate plannedEndDate) {
    }

    record Closure(String by, LocalDate endDate) {
    }

    record ConsultationView(UUID id, String veterinarian, String diagnosis, String notes, Instant consultedAt) {

        static ConsultationView of(Consultation consultation) {
            return new ConsultationView(consultation.id(), consultation.veterinarian(), consultation.diagnosis(),
                    consultation.notes(), consultation.consultedAt());
        }
    }

    record TreatmentView(UUID id, String prescribedBy, String name, String dosage, UUID consultationId,
                         LocalDate startDate, LocalDate plannedEndDate, boolean closed, LocalDate endDate,
                         String closedBy, Instant closedAt) {

        static TreatmentView of(Treatment treatment) {
            return new TreatmentView(treatment.id(), treatment.prescribedBy(), treatment.name(), treatment.dosage(),
                    treatment.consultationId(), treatment.startDate(), treatment.plannedEndDate(),
                    treatment.isClosed(), treatment.endDate(), treatment.closedBy(), treatment.closedAt());
        }
    }

    record FlaggedObservationView(UUID observationId, String author, String text, Instant observedAt,
                                  String flaggedBy, Instant flaggedAt) {

        static FlaggedObservationView of(FlaggedObservation observation) {
            return new FlaggedObservationView(observation.observationId(), observation.author(),
                    observation.text(), observation.observedAt(), observation.flaggedBy(), observation.flaggedAt());
        }
    }

    record JournalView(UUID id, String by, String action, UUID targetId, String summary, Instant at) {

        static JournalView of(JournalEntry entry) {
            return new JournalView(entry.id(), entry.by(), entry.action().name(), entry.targetId(), entry.summary(),
                    entry.at());
        }
    }

    record RecordView(String animalId, List<ConsultationView> consultations, List<TreatmentView> activeTreatments,
                      List<TreatmentView> finishedTreatments, List<FlaggedObservationView> flaggedObservations,
                      List<JournalView> journal) {

        static RecordView of(MedicalRecord record) {
            return new RecordView(record.animalId(),
                    record.consultations().stream().map(ConsultationView::of).toList(),
                    record.activeTreatments().stream().map(TreatmentView::of).toList(),
                    record.finishedTreatments().stream().map(TreatmentView::of).toList(),
                    record.flaggedObservations().stream().map(FlaggedObservationView::of).toList(),
                    record.journal().stream().map(JournalView::of).toList());
        }
    }
}
