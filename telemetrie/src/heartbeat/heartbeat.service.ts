import { Injectable, Logger, OnApplicationBootstrap, OnModuleDestroy } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { MqttService } from '../mqtt/mqtt.service';
import { HEARTBEAT_TOPIC, heartbeatMessage } from './heartbeat-message';

/**
 * publie à intervalle régulier un battement de cœur pour que le backend sache que le ms tourne
 * sans outbox car un battement perdu n'est pas grave et ne doit jamais être rejoué
 */
@Injectable()
export class HeartbeatService implements OnApplicationBootstrap, OnModuleDestroy {
  private readonly logger = new Logger(HeartbeatService.name);
  private timer?: NodeJS.Timeout;

  constructor(
    private readonly mqtt: MqttService,
    private readonly config: ConfigService,
  ) {}

  onApplicationBootstrap() {
    const seconds = this.config.get<number>('heartbeat.intervalSeconds', 30);
    this.timer = setInterval(() => void this.beat(), seconds * 1000);
  }

  onModuleDestroy() {
    clearInterval(this.timer);
  }

  // en pause le ms ne traite plus rien donc on se tait pour que le backend le voie
  async beat() {
    if (this.mqtt.isPaused()) return;
    try {
      await this.mqtt.publish(HEARTBEAT_TOPIC, JSON.stringify(heartbeatMessage(new Date())), { qos: 0 });
    } catch (error) {
      // broker injoignable donc on réessaie au battement suivant
      this.logger.warn(`Battement non publié : ${(error as Error).message}`);
    }
  }
}
