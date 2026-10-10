import { Injectable } from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';
import { AttributedMeasurement } from '../ingestion/measurement';
import { MeasurementRecord } from './measurement-record.entity';

@Injectable()
export class MeasurementStore {
  constructor(
    @InjectRepository(MeasurementRecord)
    private readonly records: Repository<MeasurementRecord>,
  ) {}

  // Enregistre la mesure, en ignorant un doublon déjà en base
  async save(measurement: AttributedMeasurement): Promise<void> {
    await this.records
      .createQueryBuilder()
      .insert()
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
      .execute();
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
