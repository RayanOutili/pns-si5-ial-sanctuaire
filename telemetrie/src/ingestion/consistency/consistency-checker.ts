import { Measurement, Quantity } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';

// Valeurs physiquement possibles pour chaque grandeur. En dehors, le capteur
// est en panne ou mal calibré : on ne garde pas la valeur.
const BOUNDS: Record<Quantity, { min: number; max: number }> = {
  water_temperature: { min: 0, max: 40 },
};

// Tolérance sur l'horloge des capteurs, qui n'est jamais parfaitement à l'heure
const MAX_CLOCK_DRIFT_MS = 5 * 60 * 1000;

export function checkConsistency(measurement: Measurement, now: Date = new Date()): void {
  const { quantity, value, recordedAt } = measurement;

  if (!Number.isFinite(value)) {
    throw new RejectedMessageError('valeur non numérique', 'inconsistent');
  }

  const { min, max } = BOUNDS[quantity];
  if (value < min || value > max) {
    throw new RejectedMessageError(
      `${value} hors des bornes de ${quantity} (${min} à ${max})`,
      'inconsistent',
    );
  }

  if (Number.isNaN(recordedAt.getTime())) {
    throw new RejectedMessageError('date de mesure invalide', 'inconsistent');
  }
  if (recordedAt.getTime() - now.getTime() > MAX_CLOCK_DRIFT_MS) {
    throw new RejectedMessageError('date de mesure dans le futur', 'inconsistent');
  }
}
