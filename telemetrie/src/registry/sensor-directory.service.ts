import { Injectable, Logger, OnModuleInit } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { loadContract } from '../contracts/load-contract';
import { MqttService } from '../mqtt/mqtt.service';
import { SensorAssociation } from './sensor-association';

// Pas d'abonnement partagé ici : chaque instance du ms a besoin de toutes les associations
export const ASSOCIATION_TOPICS = 'evenements/capteurs/+';

// Garde en mémoire à quel sujet appartient chaque capteur. Les associations sont
// publiées par le Registre en messages retenus, donc on les reçoit toutes à l'abonnement.
@Injectable()
export class SensorDirectory implements OnModuleInit {
  private readonly logger = new Logger(SensorDirectory.name);
  private readonly associations = new Map<string, SensorAssociation>();
  private readonly validate;

  constructor(
    private readonly mqtt: MqttService,
    config: ConfigService,
  ) {
    this.validate = loadContract<SensorAssociation>(
      config.get<string>('contractsDir', ''),
      'association-capteur.schema.json',
    );
  }

  onModuleInit() {
    this.mqtt.subscribe(ASSOCIATION_TOPICS, (topic, payload) => this.handle(topic, payload));
  }

  find(deviceId: string): SensorAssociation | undefined {
    return this.associations.get(deviceId);
  }

  handle(topic: string, payload: Buffer) {
    const deviceId = topic.split('/')[2];

    // Un message retenu vide signifie que le capteur a été retiré
    if (payload.length === 0) {
      this.associations.delete(deviceId);
      this.logger.log(`Capteur ${deviceId} retiré`);
      return;
    }

    let data: unknown;
    try {
      data = JSON.parse(payload.toString());
    } catch {
      this.logger.warn(`Association ignorée sur ${topic} : pas du JSON`);
      return;
    }

    const result = this.validate(data);
    if (!result.valid) {
      this.logger.warn(`Association ignorée sur ${topic} : ${result.errors}`);
      return;
    }

    this.associations.set(result.value.deviceId, result.value);
    this.logger.log(
      `Capteur ${result.value.deviceId} rattaché à ${result.value.subject.type} ${result.value.subject.id}`,
    );
  }
}
