import { Module } from '@nestjs/common';
import { SensorDirectory } from './sensor-directory.service';

@Module({
  providers: [SensorDirectory],
  exports: [SensorDirectory],
})
export class RegistryModule {}
