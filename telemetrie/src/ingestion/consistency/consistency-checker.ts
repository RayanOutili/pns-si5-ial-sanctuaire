import { Measurement } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';
import { MeasuringRange } from '../translators';

// Tolérance sur l'horloge des capteurs, qui n'est jamais parfaitement à l'heure
const MAX_CLOCK_DRIFT_MS = 5 * 60 * 1000;

export function checkConsistency(measurement: Measurement, now: Date = new Date()): void {
  const { value, recordedAt } = measurement;

  if (!Number.isFinite(value)) {
    throw new RejectedMessageError('valeur non numérique', 'inconsistent');
  }

  if (Number.isNaN(recordedAt.getTime())) {
    throw new RejectedMessageError('date de mesure invalide', 'inconsistent');
  }
  if (recordedAt.getTime() - now.getTime() > MAX_CLOCK_DRIFT_MS) {
    throw new RejectedMessageError('date de mesure dans le futur', 'inconsistent');
  }
}

// la valeur est lisible mais sort de ce que le capteur sait mesurer
// renvoie la raison en clair ou undefined si la valeur est dans la plage
export function checkSensorRange(
  measurement: Measurement,
  range: MeasuringRange,
): string | undefined {
  const { value, unit, deviceId } = measurement;
  if (value >= range.min && value <= range.max) return undefined;
  return (
    `${value} ${unit} hors de la plage de mesure du capteur ${deviceId} ` +
    `(${range.min} à ${range.max} ${unit}), capteur en panne ou situation grave à vérifier sur place`
  );
}
