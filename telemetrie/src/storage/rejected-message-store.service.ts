import { Injectable } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import type { RejectionKind } from '../ingestion/rejected-message.error';
import { OutboxMessage, OutgoingMessage } from './outbox-message.entity';
import { RejectedMessage } from './rejected-message.entity';

// au-delà on tronque pour qu'un message énorme ne remplisse pas la base
export const MAX_STORED_PAYLOAD = 10_000;

export interface Rejection {
  topic: string;
  payload: Buffer;
  reason: string;
  kind: RejectionKind;
}

/** garde les messages capteurs rejetés pour comprendre plus tard ce qui s'est passé */
@Injectable()
export class RejectedMessageStore {
  constructor(
    @InjectRepository(RejectedMessage)
    private readonly rejects: Repository<RejectedMessage>,
  ) {}

  async save(rejection: Rejection): Promise<void> {
    await this.rejects.insert(toRow(rejection));
  }

  // le rejet et le message pour le backend dans la même transaction pour qu'il ne se perde jamais
  async saveWithMessage(rejection: Rejection, message: OutgoingMessage): Promise<void> {
    await this.rejects.manager.transaction(async (manager) => {
      await manager.insert(RejectedMessage, toRow(rejection));
      await manager.insert(OutboxMessage, { topic: message.topic, payload: message.payload });
    });
  }

  // les plus récents d'abord avec un filtre facultatif sur le type de rejet
  latest(limit: number, kind?: RejectionKind): Promise<RejectedMessage[]> {
    return this.rejects.find({
      where: kind ? { kind } : {},
      order: { receivedAt: 'DESC', id: 'DESC' },
      take: limit,
    });
  }
}

function toRow(rejection: Rejection) {
  return {
    topic: rejection.topic,
    payload: readable(rejection.payload),
    reason: rejection.reason,
    kind: rejection.kind,
  };
}

// on retire le caractère nul que PostgreSQL refuse dans un texte
function readable(payload: Buffer): string {
  return payload.toString('utf8').replace(/\u0000/g, '').slice(0, MAX_STORED_PAYLOAD);
}
