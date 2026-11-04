import { Injectable } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import type { Quantity } from '../ingestion/measurement';
import type { Subject } from '../registry/sensor-association';
import { MeasurementRecord } from './measurement-record.entity';

export type AggregateStep = 'hour' | 'day';

// vue de l'agrégat continu et durée d'une tranche pour chaque pas
export const AGGREGATES: Record<AggregateStep, { view: string; bucketMs: number }> = {
  hour: { view: 'measurements_hourly', bucketMs: 3_600_000 },
  day: { view: 'measurements_daily', bucketMs: 86_400_000 },
};

export interface SeriesWindow {
  subject: Subject;
  quantity: Quantity;
  // borne de début incluse et borne de fin exclue
  from: Date;
  to: Date;
  limit: number;
}

export interface RawPoint {
  recordedAt: Date;
  value: number;
  unit: string;
}

export interface AggregatePoint {
  bucket: Date;
  unit: string;
  average: number;
  minimum: number;
  maximum: number;
  count: number;
}

export interface LatestMeasurement {
  quantity: Quantity;
  value: number;
  unit: string;
  recordedAt: Date;
  deviceId: string;
}

interface RawRow {
  recorded_at: Date;
  value: number;
  unit: string;
}

interface AggregateRow {
  bucket: Date;
  unit: string;
  avg_value: number;
  min_value: number;
  max_value: number;
  sample_count: string;
}

interface LatestRow {
  quantity: Quantity;
  value: number;
  unit: string;
  recorded_at: Date;
  device_id: string;
}

/** lit l'historique des mesures dans la table brute et dans les agrégats continus */
@Injectable()
export class SeriesStore {
  constructor(
    @InjectRepository(MeasurementRecord)
    private readonly records: Repository<MeasurementRecord>,
  ) {}

  // l'index measurements_subject_idx sert ce filtre sur le sujet la grandeur et la date
  async raw(window: SeriesWindow): Promise<RawPoint[]> {
    const rows: RawRow[] = await this.records.query(
      `SELECT recorded_at, value, unit
         FROM measurements
        WHERE subject_type = $1 AND subject_id = $2 AND quantity = $3
          AND recorded_at >= $4 AND recorded_at < $5
        ORDER BY recorded_at
        LIMIT $6`,
      [window.subject.type, window.subject.id, window.quantity, window.from, window.to, window.limit],
    );
    return rows.map((row) => ({ recordedAt: row.recorded_at, value: row.value, unit: row.unit }));
  }

  // le nom de la vue vient de la table AGGREGATES jamais de l'appelant
  async aggregated(step: AggregateStep, window: SeriesWindow): Promise<AggregatePoint[]> {
    const rows: AggregateRow[] = await this.records.query(
      `SELECT bucket, unit, avg_value, min_value, max_value, sample_count
         FROM ${AGGREGATES[step].view}
        WHERE subject_type = $1 AND subject_id = $2 AND quantity = $3
          AND bucket >= $4 AND bucket < $5
        ORDER BY bucket
        LIMIT $6`,
      [window.subject.type, window.subject.id, window.quantity, window.from, window.to, window.limit],
    );
    return rows.map((row) => ({
      bucket: row.bucket,
      unit: row.unit,
      average: row.avg_value,
      minimum: row.min_value,
      maximum: row.max_value,
      // count(*) revient en bigint donc en texte
      count: Number(row.sample_count),
    }));
  }

  // une lecture par grandeur sur l'index plutôt qu'un DISTINCT ON qui parcourrait tous les chunks
  async latest(subject: Subject, quantities: Quantity[]): Promise<LatestMeasurement[]> {
    const rows: LatestRow[] = await this.records.query(
      `SELECT last.quantity, last.value, last.unit, last.recorded_at, last.device_id
         FROM unnest($3::text[]) AS wanted(quantity)
        CROSS JOIN LATERAL (
              SELECT quantity, value, unit, recorded_at, device_id
                FROM measurements
               WHERE subject_type = $1 AND subject_id = $2 AND quantity = wanted.quantity
               ORDER BY recorded_at DESC
               LIMIT 1) AS last
        ORDER BY last.quantity`,
      [subject.type, subject.id, quantities],
    );
    return rows.map((row) => ({
      quantity: row.quantity,
      value: row.value,
      unit: row.unit,
      recordedAt: row.recorded_at,
      deviceId: row.device_id,
    }));
  }
}
