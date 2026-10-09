import { Module } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { TypeOrmModule } from '@nestjs/typeorm';
import { MeasurementRecord } from './measurement-record.entity';
import { MeasurementStore } from './measurement-store.service';
import { MeasurementsTable1791122400000 } from './migrations/1791122400000-MeasurementsTable';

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
        entities: [MeasurementRecord],
        synchronize: false,
        // le schéma évolue par migrations jouées au démarrage comme Flyway côté backend
        migrations: [MeasurementsTable1791122400000],
        migrationsRun: true,
      }),
    }),
    TypeOrmModule.forFeature([MeasurementRecord]),
  ],
  providers: [MeasurementStore],
  exports: [MeasurementStore],
})
export class StorageModule {}
