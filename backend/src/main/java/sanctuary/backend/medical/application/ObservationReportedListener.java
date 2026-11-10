package sanctuary.backend.medical.application;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.ObservationReported;
import sanctuary.backend.medical.domain.FlaggedObservation;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;

/**
 * Écoute les événements du domaine de soins quotidiens.
 * Lorsqu'une observation est signalée (flagged = true), elle est rattachée au dossier médical de l'animal.
 */
@Component
public class ObservationReportedListener {

    private final MedicalRecordRepository medicalRecords;

    public ObservationReportedListener(MedicalRecordRepository medicalRecords) {
        this.medicalRecords = medicalRecords;
    }

    @EventListener
    @Transactional
    public void handleObservationReported(ObservationReported observationReported) {
        if (!observationReported.flagged()) {
            return;
        }

        MedicalRecord record = medicalRecords.findByAnimalId(observationReported.animalId())
                .orElseGet(() -> new MedicalRecord(observationReported.animalId()));

        FlaggedObservation flaggedObservation = new FlaggedObservation(
                observationReported.observationId(),
                observationReported.keeperId(),
                observationReported.content(),
                observationReported.recordedAt()
        );

        record.attachObservation(flaggedObservation);
        medicalRecords.save(record);
    }
}
