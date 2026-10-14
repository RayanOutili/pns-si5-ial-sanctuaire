import { Measurement } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';

// message de la balance ou de la mangeoire connectée avec dev l'identifiant du capteur
// w le poids en grammes u l'unité et ts la date en secondes depuis 1970
interface ScalePayload {
  dev: string;
  w: number;
  u: string;
  ts: number;
}

function isScalePayload(payload: unknown): payload is ScalePayload {
  const p = payload as Partial<ScalePayload> | null;
  return (
    typeof p === 'object' &&
    p !== null &&
    typeof p.dev === 'string' &&
    typeof p.w === 'number' &&
    typeof p.u === 'string' &&
    typeof p.ts === 'number'
  );
}

export function translateScale(payload: unknown): Measurement {
  if (!isScalePayload(payload)) {
    throw new RejectedMessageError('message de balance incomplet');
  }
  if (payload.u !== 'g') {
    throw new RejectedMessageError(`unité inconnue pour la balance : ${payload.u}`);
  }
  return {
    deviceId: payload.dev,
    quantity: 'weight',
    value: payload.w / 1000,
    unit: 'kg',
    recordedAt: new Date(payload.ts * 1000),
  };
}
