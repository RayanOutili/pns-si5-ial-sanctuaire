import { Injectable } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { IsNull, LessThan, Repository } from 'typeorm';
import { OutboxMessage } from './outbox-message.entity';

/** lecture et suivi de l'outbox pour le relais */
@Injectable()
export class OutboxStore {
  constructor(
    @InjectRepository(OutboxMessage)
    private readonly messages: Repository<OutboxMessage>,
  ) {}

  // les plus anciens d'abord pour garder l'ordre d'arrivée des mesures
  pending(limit: number): Promise<OutboxMessage[]> {
    return this.messages.find({ where: { publishedAt: IsNull() }, order: { id: 'ASC' }, take: limit });
  }

  async markPublished(id: string): Promise<void> {
    await this.messages.update(id, { publishedAt: new Date() });
  }

  // on ne garde pas indéfiniment ce qui est déjà parti
  async purgePublishedBefore(date: Date): Promise<void> {
    await this.messages.delete({ publishedAt: LessThan(date) });
  }
}
