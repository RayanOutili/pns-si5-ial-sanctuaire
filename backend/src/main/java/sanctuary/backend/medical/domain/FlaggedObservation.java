package sanctuary.backend.medical.domain;

import java.time.Instant;
import java.util.UUID;

/** une observation de soigneur signalée au vétérinaire telle qu'elle a été écrite */
public record FlaggedObservation(UUID observationId, String author, String text, Instant observedAt,
                                 String flaggedBy, Instant flaggedAt) {

    public FlaggedObservation {
        Checks.present(observationId, "l'identifiant de l'observation est obligatoire");
        Checks.text(author, "il faut dire qui a écrit l'observation");
        Checks.text(text, "le texte de l'observation est obligatoire");
        Checks.present(observedAt, "la date de l'observation est obligatoire");
        Checks.text(flaggedBy, "il faut dire qui a signalé l'observation");
        Checks.present(flaggedAt, "la date du signalement est obligatoire");
    }
}
