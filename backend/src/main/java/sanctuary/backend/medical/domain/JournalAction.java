package sanctuary.backend.medical.domain;

/** les écritures dans le dossier qui laissent une trace dans le journal */
public enum JournalAction {
    CONSULTATION_ADDED,
    TREATMENT_STARTED,
    TREATMENT_CLOSED,
    OBSERVATION_ATTACHED
}
