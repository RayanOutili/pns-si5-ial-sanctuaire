import { AttributedMeasurement } from '../ingestion/measurement';
import { OutgoingMessage } from '../storage/outbox-message.entity';
import { toMeasurementMessage } from './measurement-message';

export const SUSPECTS_TOPIC = 'evenements/mesures-suspectes';

// message au format de contrats/mesure-suspecte.schema.json
export function toSuspectMessage(measurement: AttributedMeasurement, reason: string) {
  return { ...toMeasurementMessage(measurement), reason };
}

export function suspectMessage(measurement: AttributedMeasurement, reason: string): OutgoingMessage {
  return { topic: SUSPECTS_TOPIC, payload: JSON.stringify(toSuspectMessage(measurement, reason)) };
}
