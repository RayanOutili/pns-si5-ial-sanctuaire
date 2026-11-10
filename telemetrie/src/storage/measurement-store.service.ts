import { Injectable } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import { AttributedMeasurement } from '../ingestion/measurement';
import { MeasurementRecord } from './measurement-record.entity';
import { OutboxMessage, OutgoingMessage } from './outbox-message.entity';
import { LatestMeasurement, SeriesPoint } from './series.dto';

@Injectable()
export class MeasurementStore {
  constructor(
    @InjectRepository(MeasurementRecord)
    private readonly records: Repository<MeasurementRecord>,
  ) {}

  // la mesure et son message pour le backend partent dans la même transaction
  // renvoie false si la mesure était déjà en base et qu'il n'y a donc rien à republier
  async save(measurement: AttributedMeasurement, message: OutgoingMessage): Promise<boolean> {
    return this.records.manager.transaction(async (manager) => {
      const result = await manager
        .createQueryBuilder()
        .insert()
        .into(MeasurementRecord)
        .values({
          recordedAt: measurement.recordedAt,
          deviceId: measurement.deviceId,
          quantity: measurement.quantity,
          value: measurement.value,
          unit: measurement.unit,
          subjectType: measurement.subject.type,
          subjectId: measurement.subject.id,
        })
        .orIgnore()
        .returning('recorded_at')
        .execute();
      if ((result.raw as unknown[]).length === 0) return false;

      await manager.insert(OutboxMessage, { topic: message.topic, payload: message.payload });
      return true;
    });
  }

  /** agrège les mesures par pas (par défaut par jour) pour un sujet et une grandeur donnés */
  async series(
    subjectType: string,
    subjectId: string,
    quantity: string,
    since: Date,
    until: Date,
    _step: string = 'jour',
  ): Promise<SeriesPoint[]> {
    const rawRows = await this.records.query(
      `SELECT
         DATE_TRUNC('day', recorded_at) AS date_bucket,
         ROUND(AVG(value)::numeric, 2)::float8 AS moyenne,
         ROUND(MIN(value)::numeric, 2)::float8 AS minimum,
         ROUND(MAX(value)::numeric, 2)::float8 AS maximum,
         COUNT(*)::int AS nombre,
         unit AS unite
       FROM measurements
       WHERE subject_type = $1
         AND subject_id = $2
         AND quantity = $3
         AND recorded_at >= $4
         AND recorded_at <= $5
       GROUP BY date_bucket, unit
       ORDER BY date_bucket ASC`,
      [subjectType, subjectId, quantity, since, until],
    );

    return rawRows.map((r: any) => ({
      date: r.date_bucket instanceof Date ? r.date_bucket.toISOString() : new Date(r.date_bucket).toISOString(),
      moyenne: Number(r.moyenne),
      minimum: Number(r.minimum),
      maximum: Number(r.maximum),
      nombre: Number(r.nombre),
      unite: r.unite,
    }));
  }

  /** renvoie la toute dernière mesure de chaque grandeur pour un sujet */
  async latest(subjectType: string, subjectId: string): Promise<LatestMeasurement[]> {
    const rawRows = await this.records.query(
      `SELECT DISTINCT ON (quantity)
         quantity AS grandeur,
         value AS valeur,
         unit AS unite,
         recorded_at AS date,
         device_id AS capteur
       FROM measurements
       WHERE subject_type = $1 AND subject_id = $2 AND recorded_at <= NOW()
       ORDER BY quantity, recorded_at DESC`,
      [subjectType, subjectId],
    );

    return rawRows.map((r: any) => ({
      grandeur: r.grandeur,
      valeur: Number(r.valeur),
      unite: r.unite,
      date: r.date instanceof Date ? r.date.toISOString() : new Date(r.date).toISOString(),
      capteur: r.capteur,
    }));
  }

  // sert à savoir quand reprendre la consommation après une panne de la base
  async isAvailable(): Promise<boolean> {
    try {
      await this.records.query('SELECT 1');
      return true;
    } catch {
      return false;
    }
  }
}
