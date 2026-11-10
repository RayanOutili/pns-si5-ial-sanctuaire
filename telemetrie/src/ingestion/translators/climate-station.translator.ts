import { RejectedMessageError } from '../rejected-message.error';
import type { Translation } from '.';

// message de la station climat d'un enclos qui envoie la température de l'air et l'humidité ensemble
// sn le numéro de série puis temp en °C et hum en % avec time une date ISO
interface ClimatePayload {
  sn: string;
  temp: number;
  hum: number;
  time: string;
}

// chaque grandeur devient un canal avec son propre identifiant dans le registre
// comme ça une sonde de la station peut se taire ou être déplacée sans toucher à l'autre
export const CLIMATE_CHANNELS = { air_temperature: 't', air_humidity: 'h' } as const;

function isClimatePayload(payload: unknown): payload is ClimatePayload {
  const p = payload as Partial<ClimatePayload> | null;
  return (
    typeof p === 'object' &&
    p !== null &&
    typeof p.sn === 'string' &&
    typeof p.temp === 'number' &&
    typeof p.hum === 'number' &&
    typeof p.time === 'string'
  );
}

export function translateClimateStation(payload: unknown): Translation {
  if (!isClimatePayload(payload)) {
    throw new RejectedMessageError('message de station climat incomplet');
  }
  const recordedAt = new Date(payload.time);
  return {
    device: payload.sn,
    measurements: [
      {
        deviceId: `${payload.sn}-${CLIMATE_CHANNELS.air_temperature}`,
        quantity: 'air_temperature',
        value: payload.temp,
        unit: '°C',
        recordedAt,
      },
      {
        deviceId: `${payload.sn}-${CLIMATE_CHANNELS.air_humidity}`,
        quantity: 'air_humidity',
        value: payload.hum,
        unit: '%',
        recordedAt,
      },
    ],
  };
}
