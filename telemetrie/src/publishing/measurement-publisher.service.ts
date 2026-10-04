import { Injectable } from '@nestjs/common';
import { AttributedMeasurement } from '../ingestion/measurement';
import { MqttService } from '../mqtt/mqtt.service';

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

// Republie les mesures vérifiées pour le backend. QoS 1 : si le backend est arrêté,
// le broker garde les messages et les lui donne à sa reconnexion.
@Injectable()
export class MeasurementPublisher {
  constructor(private readonly mqtt: MqttService) {}

  async publish(measurement: AttributedMeasurement): Promise<void> {
    await this.mqtt.publish(MEASUREMENTS_TOPIC, JSON.stringify(toMeasurementMessage(measurement)), {
      qos: 1,
    });
  }
}
