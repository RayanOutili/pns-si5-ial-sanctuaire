import { Column, Entity, PrimaryColumn } from 'typeorm';

// Ligne de l'hypertable measurements (la table est créée par db/init.sql)
@Entity({ name: 'measurements' })
export class MeasurementRecord {
  @PrimaryColumn({ name: 'recorded_at', type: 'timestamptz' })
  recordedAt!: Date;

  @PrimaryColumn({ name: 'device_id', type: 'text' })
  deviceId!: string;

  @PrimaryColumn({ type: 'text' })
  quantity!: string;

  @Column({ type: 'double precision' })
  value!: number;

  @Column({ type: 'text' })
  unit!: string;

  @Column({ name: 'subject_type', type: 'text', nullable: true })
  subjectType!: string | null;

  @Column({ name: 'subject_id', type: 'text', nullable: true })
  subjectId!: string | null;
}
