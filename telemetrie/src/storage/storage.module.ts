import { Module } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { TypeOrmModule } from '@nestjs/typeorm';
import { MeasurementRecord } from './measurement-record.entity';
import { MeasurementStore } from './measurement-store.service';
import { MeasurementsTable1791122400000 } from './migrations/1791122400000-MeasurementsTable';
import { Outbox1791574200000 } from './migrations/1791574200000-Outbox';
import { OutboxMessage } from './outbox-message.entity';
import { OutboxStore } from './outbox-store.service';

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
        entities: [MeasurementRecord, OutboxMessage],
        synchronize: false,
        // le schéma évolue par migrations jouées au démarrage comme Flyway côté backend
        migrations: [MeasurementsTable1791122400000, Outbox1791574200000],
        migrationsRun: true,
      }),
    }),
    TypeOrmModule.forFeature([MeasurementRecord, OutboxMessage]),
  ],
  providers: [MeasurementStore, OutboxStore],
  exports: [MeasurementStore, OutboxStore],
})
export class StorageModule {}
