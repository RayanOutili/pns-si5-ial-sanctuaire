package sanctuary.backend.medical.application;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.ObservationFlagged;
import sanctuary.backend.medical.domain.FlaggedObservation;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;

/**
 * ajoute au dossier de l'animal l'observation que les soins ont signalée
 * l'événement porte tout le nécessaire donc le dossier ne lit jamais les tables des soins
 */
@Service
public class AttachFlaggedObservation {

    private final MedicalRecordRepository records;

    public AttachFlaggedObservation(MedicalRecordRepository records) {
        this.records = records;
    }

    // l'événement arrive après la validation de la transaction des soins donc il faut une transaction à nous
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(ObservationFlagged event) {
        MedicalRecord record = records.load(event.animalId());
        FlaggedObservation observation = new FlaggedObservation(event.observationId(), event.author(),
                event.text(), event.observedAt(), event.flaggedBy(), event.flaggedAt());
        // un événement reçu deux fois ne change rien au dossier
        if (record.attachObservation(observation, Instant.now())) {
            records.save(record);
        }
    }
}
