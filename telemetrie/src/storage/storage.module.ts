import { Module } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { TypeOrmModule } from '@nestjs/typeorm';
import { MeasurementRecord } from './measurement-record.entity';
import { MeasurementStore } from './measurement-store.service';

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
        // Le schéma est géré par db/init.sql, jamais par TypeORM
        synchronize: false,
      }),
    }),
    TypeOrmModule.forFeature([MeasurementRecord]),
  ],
  providers: [MeasurementStore],
  exports: [MeasurementStore],
})
export class StorageModule {}
