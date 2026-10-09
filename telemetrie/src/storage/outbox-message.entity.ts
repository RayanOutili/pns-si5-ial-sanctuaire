import { Column, Entity, PrimaryGeneratedColumn } from 'typeorm';

// un message à publier sur le broker
export interface OutgoingMessage {
  topic: string;
  payload: string;
}

// ligne de l'outbox écrite dans la même transaction que la mesure puis publiée par le relais
@Entity({ name: 'outbox' })
export class OutboxMessage {
  @PrimaryGeneratedColumn({ type: 'bigint' })
  id!: string;

  @Column({ type: 'text' })
  topic!: string;

  @Column({ type: 'text' })
  payload!: string;

  @Column({ name: 'created_at', type: 'timestamptz', default: () => 'now()' })
  createdAt!: Date;

  @Column({ name: 'published_at', type: 'timestamptz', nullable: true })
  publishedAt!: Date | null;
}
