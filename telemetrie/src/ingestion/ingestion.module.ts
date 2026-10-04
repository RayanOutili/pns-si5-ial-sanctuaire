import { Module } from '@nestjs/common';
import { RegistryModule } from '../registry/registry.module';
import { StorageModule } from '../storage/storage.module';
import { IngestionService } from './ingestion.service';

@Module({
  imports: [StorageModule, RegistryModule],
  providers: [IngestionService],
})
export class IngestionModule {}
