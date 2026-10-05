import { Measurement } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';
import { translatePoolProbe } from './pool-probe.translator';

// Un traducteur par type de capteur, repéré par le 2e niveau du topic :
// capteurs/<type>/<deviceId>
const translators: Record<string, (payload: unknown) => Measurement> = {
  'sonde-bassin': translatePoolProbe,
};

export function translate(sensorType: string, payload: unknown): Measurement {
  const translator = translators[sensorType];
  if (!translator) {
    throw new RejectedMessageError(`type de capteur inconnu : ${sensorType}`);
  }
  return translator(payload);
}
