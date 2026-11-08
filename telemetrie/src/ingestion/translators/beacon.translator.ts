import { Measurement } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';

// la passerelle Bluetooth de l'enclos dit si elle capte la balise que porte l'animal
// beacon l'identifiant de la balise puis inRange vrai si elle la capte et rssi la force du signal en dBm
// at la date ISO du constat
interface BeaconPayload {
  beacon: string;
  inRange: boolean;
  rssi?: number;
  at: string;
}

function isBeaconPayload(payload: unknown): payload is BeaconPayload {
  const p = payload as Partial<BeaconPayload> | null;
  return (
    typeof p === 'object' &&
    p !== null &&
    typeof p.beacon === 'string' &&
    typeof p.inRange === 'boolean' &&
    typeof p.at === 'string'
  );
}

// presence vaut 1 quand l'animal est dans son enclos et 0 sinon
export function translateBeacon(payload: unknown): Measurement {
  if (!isBeaconPayload(payload)) {
    throw new RejectedMessageError('message de balise incomplet');
  }
  return {
    deviceId: payload.beacon,
    quantity: 'presence',
    value: payload.inRange ? 1 : 0,
    unit: 'état',
    recordedAt: new Date(payload.at),
  };
}
