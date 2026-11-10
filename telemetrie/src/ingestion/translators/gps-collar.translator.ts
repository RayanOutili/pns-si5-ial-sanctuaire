import { RejectedMessageError } from '../rejected-message.error';
import type { Translation } from '.';

// position envoyée par le collier GPS avec dev l'identifiant du collier
// lat et lon en degrés décimaux puis sat le nombre de satellites captés et utc la date ISO du point
interface GpsPayload {
  dev: string;
  lat: number;
  lon: number;
  sat: number;
  utc: string;
}

// sous 4 satellites le récepteur n'a pas de point fiable en 3D
export const MIN_SATELLITES = 4;

function isGpsPayload(payload: unknown): payload is GpsPayload {
  const p = payload as Partial<GpsPayload> | null;
  return (
    typeof p === 'object' &&
    p !== null &&
    typeof p.dev === 'string' &&
    typeof p.lat === 'number' &&
    typeof p.lon === 'number' &&
    typeof p.sat === 'number' &&
    typeof p.utc === 'string'
  );
}

// la latitude et la longitude deviennent deux canaux du collier comme pour la station climat
export function translateGpsCollar(payload: unknown): Translation {
  if (!isGpsPayload(payload)) {
    throw new RejectedMessageError('message de collier GPS incomplet');
  }
  if (payload.sat < MIN_SATELLITES) {
    throw new RejectedMessageError(
      `position du collier ${payload.dev} sans point fiable (${payload.sat} satellites)`,
      'inconsistent',
    );
  }
  const recordedAt = new Date(payload.utc);
  return {
    device: payload.dev,
    measurements: [
      { deviceId: `${payload.dev}-lat`, quantity: 'latitude', value: payload.lat, unit: '°', recordedAt },
      { deviceId: `${payload.dev}-lon`, quantity: 'longitude', value: payload.lon, unit: '°', recordedAt },
    ],
  };
}
