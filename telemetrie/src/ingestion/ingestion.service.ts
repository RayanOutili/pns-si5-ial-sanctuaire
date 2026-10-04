import { Injectable, Logger, OnModuleInit } from '@nestjs/common';
import { MqttService } from '../mqtt/mqtt.service';
import { checkConsistency } from './consistency/consistency-checker';
import { Measurement } from './measurement';
import { RejectedMessageError } from './rejected-message.error';
import { translate } from './translators';

// Abonnement partagé : si on lance plusieurs instances du ms,
// le broker répartit les messages entre elles
export const SENSOR_TOPICS = '$share/telemetry/capteurs/#';

@Injectable()
export class IngestionService implements OnModuleInit {
  private readonly logger = new Logger(IngestionService.name);

  constructor(private readonly mqtt: MqttService) {}

  onModuleInit() {
    this.mqtt.subscribe(SENSOR_TOPICS, (topic, payload) => this.handle(topic, payload));
  }

  // Transforme un message brut en mesure vérifiée, ou le rejette en expliquant pourquoi
  handle(topic: string, payload: Buffer): Measurement | undefined {
    try {
      const [, sensorType, deviceId] = topic.split('/');
      const measurement = translate(sensorType, this.parse(payload));
      if (measurement.deviceId !== deviceId) {
        throw new RejectedMessageError(
          `le message vient de ${measurement.deviceId} mais arrive sur le topic de ${deviceId}`,
        );
      }
      checkConsistency(measurement);
      this.logger.log(`Mesure reçue de ${deviceId} : ${measurement.value} ${measurement.unit}`);
      return measurement;
    } catch (error) {
      if (!(error instanceof RejectedMessageError)) throw error;
      this.logger.warn(`Message rejeté sur ${topic} : ${error.message}`);
      return undefined;
    }
  }

  private parse(payload: Buffer): unknown {
    try {
      return JSON.parse(payload.toString());
    } catch {
      throw new RejectedMessageError('le message n\'est pas du JSON');
    }
  }
}
