import { Injectable, Logger, OnModuleInit } from '@nestjs/common';
import { MqttService } from '../mqtt/mqtt.service';
import { MeasurementStore } from '../storage/measurement-store.service';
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

  constructor(
    private readonly mqtt: MqttService,
    private readonly store: MeasurementStore,
  ) {}

  onModuleInit() {
    this.mqtt.subscribe(SENSOR_TOPICS, (topic, payload) => {
      this.handle(topic, payload).catch((error: Error) =>
        this.logger.error(`Échec du traitement du message ${topic} : ${error.message}`),
      );
    });
  }

  // Message brut : traduction, vérification, enregistrement.
  // Renvoie la mesure enregistrée, ou undefined si le message est rejeté.
  async handle(topic: string, payload: Buffer): Promise<Measurement | undefined> {
    let measurement: Measurement;
    try {
      const [, sensorType, deviceId] = topic.split('/');
      measurement = translate(sensorType, this.parse(payload));
      if (measurement.deviceId !== deviceId) {
        throw new RejectedMessageError(
          `le message vient de ${measurement.deviceId} mais arrive sur le topic de ${deviceId}`,
        );
      }
      checkConsistency(measurement);
    } catch (error) {
      if (!(error instanceof RejectedMessageError)) throw error;
      this.logger.warn(`Message rejeté sur ${topic} : ${error.message}`);
      return undefined;
    }

    await this.store.save(measurement);
    this.logger.log(
      `Mesure enregistrée pour ${measurement.deviceId} : ${measurement.value} ${measurement.unit}`,
    );
    return measurement;
  }

  private parse(payload: Buffer): unknown {
    try {
      return JSON.parse(payload.toString());
    } catch {
      throw new RejectedMessageError('le message n\'est pas du JSON');
    }
  }
}
