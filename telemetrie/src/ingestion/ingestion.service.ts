import { Injectable, Logger, OnModuleInit } from '@nestjs/common';
import { MqttService } from '../mqtt/mqtt.service';
import { measurementMessage } from '../publishing/measurement-message';
import { OutboxRelay } from '../publishing/outbox-relay.service';
import { suspectMessage } from '../publishing/suspect-message';
import { SensorDirectory } from '../registry/sensor-directory.service';
import { MeasurementStore } from '../storage/measurement-store.service';
import { RejectedMessageStore } from '../storage/rejected-message-store.service';
import { checkConsistency, checkSensorRange } from './consistency/consistency-checker';
import { AttributedMeasurement, Measurement } from './measurement';
import { RejectedMessageError } from './rejected-message.error';
import { measuringRange, translate } from './translators';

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
  // puis republication de chaque mesure propre pour le backend.
  // Renvoie les mesures enregistrées, aucune si le message est rejeté.
  async handle(topic: string, payload: Buffer): Promise<AttributedMeasurement[]> {
    const [, sensorType, deviceId] = topic.split('/');
    let measurements: AttributedMeasurement[];
    try {
      const translation = translate(sensorType, this.parse(payload));
      if (translation.device !== deviceId) {
        throw new RejectedMessageError(
          `le message vient de ${translation.device} mais arrive sur le topic de ${deviceId}`,
        );
      }
      // un seul canal illisible rejette tout le message pour ne pas en garder une moitié
      measurements = translation.measurements.map((translated) => {
        checkConsistency(translated);
        return this.attribute(translated);
      });
    } catch (error) {
      if (!(error instanceof RejectedMessageError)) throw error;
      this.logger.warn(`Message rejeté sur ${topic} : ${error.message}`);
      // on garde le message brut et la raison pour pouvoir comprendre plus tard
      await this.rejects.save({ topic, payload, reason: error.message, kind: error.kind });
      return [];
    }

    const saved: AttributedMeasurement[] = [];
    for (const measurement of measurements) {
      if (await this.keep(topic, payload, sensorType, measurement)) saved.push(measurement);
    }
    return saved;
  }

  private async keep(
    topic: string,
    payload: Buffer,
    sensorType: string,
    measurement: AttributedMeasurement,
  ): Promise<boolean> {
    // une valeur que le capteur ne sait pas mesurer reste hors des courbes
    // mais part au backend comme mesure suspecte car ce peut être une vraie urgence
    const outOfRange = checkSensorRange(measurement, measuringRange(sensorType, measurement.quantity));
    if (outOfRange) {
      await this.rejects.saveWithMessage(
        { topic, payload, reason: outOfRange, kind: 'out_of_sensor_range' },
        suspectMessage(measurement, outOfRange),
      );
      void this.relay.kick();
      this.logger.warn(`Mesure suspecte sur ${topic} : ${outOfRange}`);
      return false;
    }

    const saved = await this.store.save(measurement, measurementMessage(measurement));
    // le relais publie tout de suite sans attendre sa prochaine passe
    if (saved) void this.relay.kick();
    this.logger.log(
      `Mesure enregistrée pour ${measurement.subject.type} ${measurement.subject.id} : ${measurement.value} ${measurement.unit}`,
    );
    return true;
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
