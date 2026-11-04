import { Module } from '@nestjs/common';
import { ConfigModule } from '@nestjs/config';
import configuration from './config/configuration';
import { HealthController } from './health/health.controller';
import { HeartbeatModule } from './heartbeat/heartbeat.module';
import { IngestionModule } from './ingestion/ingestion.module';
import { MqttModule } from './mqtt/mqtt.module';
import { SeriesModule } from './series/series.module';

@Module({
  imports: [
    ConfigModule.forRoot({ isGlobal: true, load: [configuration] }),
    MqttModule,
    IngestionModule,
    HeartbeatModule,
    SeriesModule,
  ],
  controllers: [HealthController],
})
export class AppModule {}
