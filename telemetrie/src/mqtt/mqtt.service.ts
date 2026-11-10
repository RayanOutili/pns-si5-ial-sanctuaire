import { Injectable, Logger, OnModuleDestroy, OnModuleInit } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { connect, IClientPublishOptions, IPublishPacket, MqttClient } from 'mqtt';
import { mqttCredentials } from './mqtt-credentials';
import { topicMatches } from './topic-matches';

export type MessageHandler = (topic: string, payload: Buffer) => void | Promise<void>;

interface Subscription {
  filter: string;
  handler: MessageHandler;
}

// délai avant de se reconnecter après un message qu'on n'a pas réussi à traiter
export const RETRY_DELAY_MS = 5000;

// Connexion unique au broker, partagée par tout le ms
@Injectable()
export class MqttService implements OnModuleInit, OnModuleDestroy {
  private readonly logger = new Logger(MqttService.name);
  private readonly subscriptions: Subscription[] = [];
  private client?: MqttClient;
  private publisher?: MqttClient;
  private stopping = false;
  private paused = false;
  private canResume: () => Promise<boolean> = async () => true;

  constructor(private readonly config: ConfigService) {}

  onModuleInit() {
    this.openPublisher();
  }

  // on n'ouvre la connexion des capteurs qu'à la demande pour laisser l'annuaire se charger avant
  start() {
    if (!this.client) this.open();
  }

  // après un échec on ne reprend la consommation que quand cette condition est vraie
  resumeWhen(condition: () => Promise<boolean>) {
    this.canResume = condition;
  }

  isPaused(): boolean {
    return this.paused;
  }

  subscribe(filter: string, handler: MessageHandler) {
    this.subscriptions.push({ filter, handler });
    if (this.client?.connected) {
      this.client.subscribe(filter, { qos: 1 });
    }
  }

  async publish(topic: string, payload: string, options: IClientPublishOptions = {}) {
    if (!this.publisher) throw new Error('client MQTT non initialisé');
    await this.publisher.publishAsync(topic, payload, options);
  }

  async onModuleDestroy() {
    this.stopping = true;
    await this.client?.endAsync();
    await this.publisher?.endAsync();
  }

  // on publie par une connexion à part car celle des capteurs ne lit plus rien
  // tant que le message en cours n'est pas acquitté et ne verrait jamais l'accusé du broker
  private openPublisher() {
    const url = this.config.get<string>('mqtt.url', 'mqtt://localhost:1883');
    this.publisher = connect(url, {
      clientId: `telemetry-publisher-${Math.random().toString(16).slice(2, 10)}`,
      ...mqttCredentials(this.config),
      protocolVersion: 5,
      reconnectPeriod: 2000,
      // un battement de cœur envoyé hors connexion est jeté plutôt que rejoué en rafale à la reconnexion
      queueQoSZero: false,
    });
    this.publisher.on('error', (err) => this.logger.warn(`Erreur MQTT : ${err.message}`));
  }

  private open() {
    const url = this.config.get<string>('mqtt.url', 'mqtt://localhost:1883');
    // session persistante donc EMQX met de côté les mesures qui arrivent pendant un arrêt
    const client = connect(url, {
      clientId: this.config.get<string>('mqtt.clientId', 'telemetry'),
      ...mqttCredentials(this.config),
      clean: false,
      properties: {
        sessionExpiryInterval: this.config.get<number>('mqtt.sessionExpirySeconds', 86400),
      },
      protocolVersion: 5,
      reconnectPeriod: 2000,
    });
    this.client = client;

    client.on('connect', () => {
      this.logger.log(`Connecté au broker ${url}`);
      // Après une reconnexion, on se réabonne à tout
      for (const { filter } of this.subscriptions) {
        client.subscribe(filter, { qos: 1 });
      }
    });
    client.on('error', (err) => this.logger.warn(`Erreur MQTT : ${err.message}`));

    // un message à la fois et l'accusé de réception ne part qu'une fois le message traité
    client.handleMessage = (packet, done) => {
      const { topic, payload } = packet as IPublishPacket;
      this.dispatch(topic, payload as Buffer).then(
        () => done(),
        (error: Error) => this.recoverFrom(client, topic, error),
      );
    };
  }

  // on coupe sans acquitter donc EMQX nous redonnera le message à la reconnexion
  private recoverFrom(client: MqttClient, topic: string, error: Error) {
    this.logger.error(`Échec du traitement du message ${topic}, il sera rejoué : ${error.message}`);
    this.paused = true;
    client.end(true, () => this.retryLater());
  }

  private retryLater() {
    if (this.stopping) return;
    setTimeout(() => {
      void this.canResume()
        .catch(() => false)
        .then((ok) => {
          if (!ok) return this.retryLater();
          this.paused = false;
          this.logger.log('Reprise de la consommation des messages');
          this.open();
        });
    }, RETRY_DELAY_MS);
  }

  private async dispatch(topic: string, payload: Buffer) {
    for (const { filter, handler } of this.subscriptions) {
      if (topicMatches(filter, topic)) await handler(topic, payload);
    }
  }
}
