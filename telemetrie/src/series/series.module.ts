import { Module } from '@nestjs/common';
import { StorageModule } from '../storage/storage.module';
import { SeriesController } from './series.controller';
import { SeriesService } from './series.service';

@Module({
  imports: [StorageModule],
  controllers: [SeriesController],
  providers: [SeriesService],
})
export class SeriesModule {}
