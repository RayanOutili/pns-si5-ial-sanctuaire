import { Module } from '@nestjs/common';
import { MeasurementPublisher } from './measurement-publisher.service';

@Module({
  providers: [MeasurementPublisher],
  exports: [MeasurementPublisher],
})
export class PublishingModule {}
