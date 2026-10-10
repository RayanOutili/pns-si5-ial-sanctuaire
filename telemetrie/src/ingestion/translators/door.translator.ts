import { Measurement } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';

// message du capteur de porte avec id l'identifiant du capteur
// etat qui vaut ouverte ou fermee et horodatage une date ISO
interface DoorPayload {
  id: string;
  etat: string;
  horodatage: string;
}

// ce fabricant décrit l'état en toutes lettres et on le ramène à un nombre
const STATES: Record<string, number> = { ouverte: 1, fermee: 0 };

function isDoorPayload(payload: unknown): payload is DoorPayload {
  const p = payload as Partial<DoorPayload> | null;
  return (
    typeof p === 'object' &&
    p !== null &&
    typeof p.id === 'string' &&
    typeof p.etat === 'string' &&
    typeof p.horodatage === 'string'
  );
}

export function translateDoor(payload: unknown): Measurement {
  if (!isDoorPayload(payload)) {
    throw new RejectedMessageError('message de capteur de porte incomplet');
  }
  if (!(payload.etat in STATES)) {
    throw new RejectedMessageError(`état de porte inconnu : ${payload.etat}`);
  }
  return {
    deviceId: payload.id,
    quantity: 'door_state',
    value: STATES[payload.etat],
    unit: 'état',
    recordedAt: new Date(payload.horodatage),
  };
}
