/** les formes renvoyées par les routes du backend champ pour champ */

export type Subject = { type: string; id: string };

export type AlertStatus = 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED';
export type AlertKind = 'OUT_OF_NORMAL_RANGE' | 'ON_SITE_CHECK' | 'TELEMETRY_SILENT' | 'SENSOR_SILENT';

export type Alert = {
  id: string;
  subject: Subject;
  quantity: string;
  kind: AlertKind;
  value: number;
  unit: string;
  reason: string;
  status: AlertStatus;
  raisedAt: string;
  acknowledgedBy: string | null;
  acknowledgedAt: string | null;
  resolvedAt: string | null;
  resolvedBy: string | null;
};

export type Enclosure = {
  id: string;
  name: string;
  type: string;
  capacity: number;
  animals: string[];
  keepers: string[];
};

export type Animal = {
  id: string;
  name: string;
  species: string;
  sex: 'FEMALE' | 'MALE' | 'UNKNOWN';
  birthDate: string | null;
  arrivalDate: string;
  enclosureId: string | null;
};

export type Sensor = {
  deviceId: string;
  quantity: string;
  subject: Subject;
};

export type NormalRange = {
  min: number;
  max: number;
  tolerance: number;
  minDurationSeconds: number;
};

export type MonitoringProfile = {
  type: string;
  id: string;
  ranges: Record<string, NormalRange>;
};

export type Eaten = 'ALL' | 'PARTLY' | 'NOTHING';

export type Observation = {
  id: string;
  animalId: string;
  author: string;
  text: string;
  observedAt: string;
  flagged: boolean;
};

export type Meal = {
  id: string;
  animalId: string;
  author: string;
  mealAt: string;
  food: string;
  quantityGrams: number;
  eaten: Eaten;
};

export type Consultation = {
  id: string;
  veterinarian: string;
  diagnosis: string;
  notes: string;
  consultedAt: string;
};

export type Treatment = {
  id: string;
  prescribedBy: string;
  name: string;
  dosage: string;
  consultationId: string | null;
  startDate: string;
  plannedEndDate: string;
  closed: boolean;
  endDate: string | null;
};

export type FlaggedObservation = {
  observationId: string;
  author: string;
  text: string;
  observedAt: string;
};

export type JournalEntry = {
  id: string;
  by: string;
  action: 'CONSULTATION_ADDED' | 'TREATMENT_STARTED' | 'TREATMENT_CLOSED' | 'OBSERVATION_ATTACHED';
  targetId: string;
  summary: string;
  at: string;
};

export type MedicalRecord = {
  animalId: string;
  consultations: Consultation[];
  activeTreatments: Treatment[];
  finishedTreatments: Treatment[];
  flaggedObservations: FlaggedObservation[];
  journal: JournalEntry[];
};

export type SeriesPoint = {
  date: string;
  moyenne: number;
  minimum: number;
  maximum: number;
  nombre: number;
  unite: string;
};

export type LatestMeasurement = {
  grandeur: string;
  valeur: number;
  unite: string;
  date: string;
  capteur: string;
};
