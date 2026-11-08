import { Measurement } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';

// lecture d'une puce thermique implantée sous la peau de l'animal
// le lecteur à l'entrée de l'abri la lit quand l'animal passe avec chip l'identifiant de la puce
// dC la température en dixièmes de degré et ts la date en secondes depuis 1970
interface ThermalChipPayload {
  chip: string;
  dC: number;
  ts: number;
}

function isThermalChipPayload(payload: unknown): payload is ThermalChipPayload {
  const p = payload as Partial<ThermalChipPayload> | null;
  return (
    typeof p === 'object' &&
    p !== null &&
    typeof p.chip === 'string' &&
    typeof p.dC === 'number' &&
    typeof p.ts === 'number'
  );
}

export function translateThermalChip(payload: unknown): Measurement {
  if (!isThermalChipPayload(payload)) {
    throw new RejectedMessageError('lecture de puce thermique incomplète');
  }
  return {
    deviceId: payload.chip,
    quantity: 'body_temperature',
    value: payload.dC / 10,
    unit: '°C',
    recordedAt: new Date(payload.ts * 1000),
  };
}
