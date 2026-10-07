import { Injectable, Logger, OnModuleDestroy, OnModuleInit } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { connect, IClientPublishOptions, MqttClient } from 'mqtt';
import { topicMatches } from './topic-matches';

export type MessageHandler = (topic: string, payload: Buffer) => void;

interface Subscription {
  filter: string;
  handler: MessageHandler;
}

// Connexion unique au broker, partagée par tout le ms
@Injectable()
export class MqttService implements OnModuleInit, OnModuleDestroy {
  private readonly logger = new Logger(MqttService.name);
  private readonly subscriptions: Subscription[] = [];
  private client?: MqttClient;

  constructor(private readonly config: ConfigService) {}

  onModuleInit() {
    const url = this.config.get<string>('mqtt.url', 'mqtt://localhost:1883');
    // session persistante donc EMQX met de côté les mesures qui arrivent pendant un arrêt
    this.client = connect(url, {
      clientId: this.config.get<string>('mqtt.clientId', 'telemetry'),
      clean: false,
      properties: {
        sessionExpiryInterval: this.config.get<number>('mqtt.sessionExpirySeconds', 86400),
      },
      protocolVersion: 5,
      reconnectPeriod: 2000,
    });

    this.client.on('connect', () => {
      this.logger.log(`Connecté au broker ${url}`);
      // Après une reconnexion, on se réabonne à tout
      for (const { filter } of this.subscriptions) {
        this.client?.subscribe(filter, { qos: 1 });
      }
    });
    this.client.on('error', (err) => this.logger.warn(`Erreur MQTT : ${err.message}`));
    this.client.on('message', (topic, payload) => this.dispatch(topic, payload));
  }

  subscribe(filter: string, handler: MessageHandler) {
    this.subscriptions.push({ filter, handler });
    if (this.client?.connected) {
      this.client.subscribe(filter, { qos: 1 });
    }
  }

  async publish(topic: string, payload: string, options: IClientPublishOptions = {}) {
    if (!this.client) throw new Error('client MQTT non initialisé');
    await this.client.publishAsync(topic, payload, options);
  }

  async onModuleDestroy() {
    await this.client?.endAsync();
  }

  private dispatch(topic: string, payload: Buffer) {
    for (const { filter, handler } of this.subscriptions) {
      if (topicMatches(filter, topic)) handler(topic, payload);
    }
  }
}
