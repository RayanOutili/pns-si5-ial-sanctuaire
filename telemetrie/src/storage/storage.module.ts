import { Module } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { TypeOrmModule } from '@nestjs/typeorm';
import { MeasurementRecord } from './measurement-record.entity';
import { MeasurementStore } from './measurement-store.service';
import { MeasurementsTable1791122400000 } from './migrations/1791122400000-MeasurementsTable';
import { Outbox1791574200000 } from './migrations/1791574200000-Outbox';
import { OutboxMessage } from './outbox-message.entity';
import { OutboxStore } from './outbox-store.service';
import { RejectedMessages1791576000000 } from './migrations/1791576000000-RejectedMessages';
import { OutOfSensorRange1791578400000 } from './migrations/1791578400000-OutOfSensorRange';
import { DemoMeasurements1791580000000 } from './migrations/1791580000000-DemoMeasurements';
import { RejectedMessage } from './rejected-message.entity';
import { RejectedMessageStore } from './rejected-message-store.service';
import { SeriesController } from './series.controller';

@Module({
  imports: [
    TypeOrmModule.forRootAsync({
      inject: [ConfigService],
      useFactory: (config: ConfigService) => ({
        type: 'postgres',
        host: config.get<string>('database.host'),
        port: config.get<number>('database.port'),
        database: config.get<string>('database.name'),
        username: config.get<string>('database.user'),
        password: config.get<string>('database.password'),
        entities: [MeasurementRecord, OutboxMessage, RejectedMessage],
        synchronize: false,
        // le schéma évolue par migrations jouées au démarrage comme Flyway côté backend
        migrations: [
          MeasurementsTable1791122400000,
          Outbox1791574200000,
          RejectedMessages1791576000000,
          OutOfSensorRange1791578400000,
          DemoMeasurements1791580000000,
        ],
        migrationsRun: true,
      }),
    }),
    TypeOrmModule.forFeature([MeasurementRecord, OutboxMessage, RejectedMessage]),
  ],
  controllers: [SeriesController],
  providers: [MeasurementStore, OutboxStore, RejectedMessageStore],
  exports: [MeasurementStore, OutboxStore, RejectedMessageStore],
})
export class StorageModule {}
