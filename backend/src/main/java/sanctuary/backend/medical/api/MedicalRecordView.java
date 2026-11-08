package sanctuary.backend.medical.api;

import java.util.List;
import sanctuary.backend.medical.domain.MedicalRecord;

public record MedicalRecordView(
        String animalId,
        List<ConsultationView> consultations,
        List<TreatmentView> activeTreatments,
        List<TreatmentView> finishedTreatments,
        List<FlaggedObservationView> flaggedObservations,
        List<JournalEntryView> journal
) {
    public static MedicalRecordView of(MedicalRecord r) {
        return new MedicalRecordView(
                r.getAnimalId(),
                r.getConsultations().stream().map(ConsultationView::of).toList(),
                r.activeTreatments().stream().map(TreatmentView::of).toList(),
                r.finishedTreatments().stream().map(TreatmentView::of).toList(),
                r.getFlaggedObservations().stream().map(FlaggedObservationView::of).toList(),
                r.getJournal().stream().map(JournalEntryView::of).toList()
        );
    }
}
