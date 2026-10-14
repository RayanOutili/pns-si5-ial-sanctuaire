import { Injectable, Logger, OnApplicationBootstrap, OnModuleDestroy } from '@nestjs/common';
import { MqttService } from '../mqtt/mqtt.service';
import { OutboxStore } from '../storage/outbox-store.service';

export const RELAY_INTERVAL_MS = 1000;
export const RELAY_BATCH_SIZE = 100;
// les messages publiés restent un jour dans l'outbox pour pouvoir enquêter puis on les purge
export const KEEP_PUBLISHED_MS = 24 * 60 * 60 * 1000;
const PURGE_EVERY_MS = 60 * 60 * 1000;

/** publie sur le broker les messages de l'outbox puis les marque comme envoyés */
@Injectable()
export class OutboxRelay implements OnApplicationBootstrap, OnModuleDestroy {
  private readonly logger = new Logger(OutboxRelay.name);
  private timer?: NodeJS.Timeout;
  private running?: Promise<void>;
  private lastPurge = 0;

  constructor(
    private readonly outbox: OutboxStore,
    private readonly mqtt: MqttService,
  ) {}

  // une passe régulière rattrape ce qui n'a pas pu partir par exemple après un arrêt
  onApplicationBootstrap() {
    this.timer = setInterval(() => void this.kick(), RELAY_INTERVAL_MS);
  }

  onModuleDestroy() {
    clearInterval(this.timer);
  }

  // lance une passe tout de suite ou rejoint celle en cours
  kick(): Promise<void> {
    this.running ??= this.run().finally(() => (this.running = undefined));
    return this.running;
  }

  private async run() {
    try {
      for (const message of await this.outbox.pending(RELAY_BATCH_SIZE)) {
        await this.mqtt.publish(message.topic, message.payload, { qos: 1 });
        // si on s'arrête juste avant cette ligne le message repartira en double et le backend le supporte
        await this.outbox.markPublished(message.id);
      }
      await this.purgeIfDue();
    } catch (error) {
      // broker ou base indisponible donc on réessaie à la passe suivante
      this.logger.warn(`Relais de l'outbox interrompu : ${(error as Error).message}`);
    }
  }

  private async purgeIfDue() {
    const now = Date.now();
    if (now - this.lastPurge < PURGE_EVERY_MS) return;
    this.lastPurge = now;
    await this.outbox.purgePublishedBefore(new Date(now - KEEP_PUBLISHED_MS));
  }
}
