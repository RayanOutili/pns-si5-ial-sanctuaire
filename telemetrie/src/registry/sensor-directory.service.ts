import { Injectable, Logger, OnModuleDestroy, OnModuleInit } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { connect, MqttClient } from 'mqtt';
import { loadContract } from '../contracts/load-contract';
import { mqttCredentials } from '../mqtt/mqtt-credentials';
import { SensorAssociation } from './sensor-association';

export const ASSOCIATION_TOPICS = 'evenements/capteurs/+';

// les messages retenus arrivent juste après l'abonnement mais sans signal de fin
// donc l'annuaire est prêt quand plus rien n'arrive pendant ce délai
export const QUIET_PERIOD_MS = 500;
export const MAX_LOADING_MS = 5000;

// Garde en mémoire à quel sujet appartient chaque capteur. Les associations sont
// publiées par le Registre en messages retenus, donc on les reçoit toutes à l'abonnement.
@Injectable()
export class SensorDirectory implements OnModuleInit, OnModuleDestroy {
  private readonly logger = new Logger(SensorDirectory.name);
  private readonly associations = new Map<string, SensorAssociation>();
  private readonly validate;
  private readonly loaded: Promise<void>;
  private markLoaded!: () => void;
  private lastMessageAt = 0;
  private client?: MqttClient;

  constructor(private readonly config: ConfigService) {
    this.validate = loadContract<SensorAssociation>(
      config.get<string>('contractsDir', ''),
      'association-capteur.schema.json',
    );
    this.loaded = new Promise((resolve) => (this.markLoaded = resolve));
  }

  // une connexion à part et sans session rien que pour les associations
  // comme ça on les a toutes avant d'ouvrir la connexion des capteurs
  onModuleInit() {
    const url = this.config.get<string>('mqtt.url', 'mqtt://localhost:1883');
    const client = connect(url, {
      clientId: `telemetry-registry-${Math.random().toString(16).slice(2, 10)}`,
      ...mqttCredentials(this.config),
      protocolVersion: 5,
      reconnectPeriod: 2000,
    });
    this.client = client;

    client.on('connect', () => {
      client.subscribe(ASSOCIATION_TOPICS, { qos: 1 }, (error) => {
        if (!error) this.waitForQuiet();
      });
    });
    client.on('error', (err) => this.logger.warn(`Erreur MQTT : ${err.message}`));
    client.on('message', (topic, payload) => {
      this.lastMessageAt = Date.now();
      this.handle(topic, payload);
    });
  }

  async onModuleDestroy() {
    await this.client?.endAsync();
  }

  // se résout une fois toutes les associations retenues reçues
  ready(): Promise<void> {
    return this.loaded;
  }

  private waitForQuiet() {
    const start = Date.now();
    this.lastMessageAt = start;
    const timer = setInterval(() => {
      const now = Date.now();
      if (now - this.lastMessageAt >= QUIET_PERIOD_MS || now - start >= MAX_LOADING_MS) {
        clearInterval(timer);
        this.logger.log(`Annuaire chargé avec ${this.associations.size} capteur(s)`);
        this.markLoaded();
      }
    }, 100);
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
