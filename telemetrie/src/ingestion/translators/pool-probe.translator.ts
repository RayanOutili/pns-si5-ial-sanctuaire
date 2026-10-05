import { Measurement } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';

// Format envoyé par la sonde de bassin :
// {"dev":"t7","v":2480,"u":"cC","ts":1759528800}
// v est en centièmes de degré, ts en secondes depuis 1970
interface PoolProbePayload {
  dev: string;
  v: number;
  u: string;
  ts: number;
}

function isPoolProbePayload(payload: unknown): payload is PoolProbePayload {
  const p = payload as Partial<PoolProbePayload> | null;
  return (
    typeof p === 'object' &&
    p !== null &&
    typeof p.dev === 'string' &&
    typeof p.v === 'number' &&
    typeof p.u === 'string' &&
    typeof p.ts === 'number'
  );
}

export function translatePoolProbe(payload: unknown): Measurement {
  if (!isPoolProbePayload(payload)) {
    throw new RejectedMessageError('message de sonde de bassin incomplet');
  }
  if (payload.u !== 'cC') {
    throw new RejectedMessageError(`unité inconnue pour la sonde de bassin : ${payload.u}`);
  }
  return {
    deviceId: payload.dev,
    quantity: 'water_temperature',
    value: payload.v / 100,
    unit: '°C',
    recordedAt: new Date(payload.ts * 1000),
  };
}
