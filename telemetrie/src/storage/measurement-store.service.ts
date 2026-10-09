import { Injectable } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import { AttributedMeasurement } from '../ingestion/measurement';
import { MeasurementRecord } from './measurement-record.entity';
import { OutboxMessage, OutgoingMessage } from './outbox-message.entity';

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
