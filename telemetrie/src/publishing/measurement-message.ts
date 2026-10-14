import { AttributedMeasurement } from '../ingestion/measurement';
import { OutgoingMessage } from '../storage/outbox-message.entity';

export const MEASUREMENTS_TOPIC = 'evenements/mesures';

// Message au format de contrats/mesure.schema.json
export function toMeasurementMessage(measurement: AttributedMeasurement) {
  return {
    subject: measurement.subject,
    quantity: measurement.quantity,
    value: measurement.value,
    unit: measurement.unit,
    recordedAt: measurement.recordedAt.toISOString(),
    deviceId: measurement.deviceId,
  };
}

// le message à écrire dans l'outbox en même temps que la mesure
export function measurementMessage(measurement: AttributedMeasurement): OutgoingMessage {
  return {
    topic: MEASUREMENTS_TOPIC,
    payload: JSON.stringify(toMeasurementMessage(measurement)),
  };
}
