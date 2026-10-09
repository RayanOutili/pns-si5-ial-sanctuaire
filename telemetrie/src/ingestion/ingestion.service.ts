import { Injectable, Logger, OnModuleInit } from '@nestjs/common';
import { MqttService } from '../mqtt/mqtt.service';
import { measurementMessage } from '../publishing/measurement-message';
import { OutboxRelay } from '../publishing/outbox-relay.service';
import { SensorDirectory } from '../registry/sensor-directory.service';
import { MeasurementStore } from '../storage/measurement-store.service';
import { RejectedMessageStore } from '../storage/rejected-message-store.service';
import { checkConsistency } from './consistency/consistency-checker';
import { AttributedMeasurement, Measurement } from './measurement';
import { RejectedMessageError } from './rejected-message.error';
import { translate } from './translators';

// pas d'abonnement partagé car EMQX jette un message pas encore acquitté quand la seule
// instance du groupe s'arrête alors qu'il le garde pour un abonnement simple
// on assume donc une seule instance du ms
export const SENSOR_TOPICS = 'capteurs/#';

@Injectable()
export class IngestionService implements OnModuleInit {
  private readonly logger = new Logger(IngestionService.name);

  constructor(
    private readonly mqtt: MqttService,
    private readonly store: MeasurementStore,
    private readonly directory: SensorDirectory,
    private readonly relay: OutboxRelay,
    private readonly rejects: RejectedMessageStore,
  ) {}

  onModuleInit() {
    // une erreur d'enregistrement remonte jusqu'au client MQTT qui n'acquitte pas le message
    this.mqtt.subscribe(SENSOR_TOPICS, async (topic, payload) => {
      await this.handle(topic, payload);
    });
    // si la base des mesures tombe on attend qu'elle revienne avant de reprendre
    this.mqtt.resumeWhen(() => this.store.isAvailable());
    // on attend l'annuaire car EMQX livre les mesures mises de côté dès la reconnexion
    // sinon elles seraient rejetées comme venant d'un capteur inconnu
    void this.directory.ready().then(() => this.mqtt.start());
  }

  // Message brut : traduction, vérification, rattachement au sujet, enregistrement,
  // puis republication de la mesure propre pour le backend.
  // Renvoie la mesure enregistrée, ou undefined si le message est rejeté.
  async handle(topic: string, payload: Buffer): Promise<AttributedMeasurement | undefined> {
    let measurement: AttributedMeasurement;
    try {
      const [, sensorType, deviceId] = topic.split('/');
      const translated = translate(sensorType, this.parse(payload));
      if (translated.deviceId !== deviceId) {
        throw new RejectedMessageError(
          `le message vient de ${translated.deviceId} mais arrive sur le topic de ${deviceId}`,
        );
      }
      checkConsistency(translated);
      measurement = this.attribute(translated);
    } catch (error) {
      if (!(error instanceof RejectedMessageError)) throw error;
      this.logger.warn(`Message rejeté sur ${topic} : ${error.message}`);
      // on garde le message brut et la raison pour pouvoir comprendre plus tard
      await this.rejects.save({ topic, payload, reason: error.message, kind: error.kind });
      return undefined;
    }

    const saved = await this.store.save(measurement, measurementMessage(measurement));
    // le relais publie tout de suite sans attendre sa prochaine passe
    if (saved) void this.relay.kick();
    this.logger.log(
      `Mesure enregistrée pour ${measurement.subject.type} ${measurement.subject.id} : ${measurement.value} ${measurement.unit}`,
    );
    return measurement;
  }

  // Retrouve l'animal ou l'enclos du capteur grâce aux associations du Registre
  private attribute(measurement: Measurement): AttributedMeasurement {
    const association = this.directory.find(measurement.deviceId);
    if (!association) {
      throw new RejectedMessageError(
        `capteur ${measurement.deviceId} inconnu du registre`,
        'unknown_sensor',
      );
    }
    if (association.quantity !== measurement.quantity) {
      throw new RejectedMessageError(
        `le capteur ${measurement.deviceId} est déclaré pour ${association.quantity}, pas pour ${measurement.quantity}`,
        'unknown_sensor',
      );
    }
    return { ...measurement, subject: association.subject };
  }

  private parse(payload: Buffer): unknown {
    try {
      return JSON.parse(payload.toString());
    } catch {
      throw new RejectedMessageError('le message n\'est pas du JSON');
    }
  }
}
