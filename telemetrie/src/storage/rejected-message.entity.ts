import { Column, Entity, PrimaryGeneratedColumn } from 'typeorm';
import type { RejectionKind } from '../ingestion/rejected-message.error';

// un message capteur qu'on n'a pas transformé en mesure avec la raison du rejet
@Entity({ name: 'rejected_messages' })
export class RejectedMessage {
  @PrimaryGeneratedColumn({ type: 'bigint' })
  id!: string;

  @Column({ name: 'received_at', type: 'timestamptz', default: () => 'now()' })
  receivedAt!: Date;

  @Column({ type: 'text' })
  topic!: string;

  @Column({ type: 'text' })
  payload!: string;

  @Column({ type: 'text' })
  reason!: string;

  @Column({ type: 'text' })
  kind!: RejectionKind;
}
