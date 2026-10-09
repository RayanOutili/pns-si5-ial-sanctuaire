import { Module } from '@nestjs/common';
import { PublishingModule } from '../publishing/publishing.module';
import { RegistryModule } from '../registry/registry.module';
import { StorageModule } from '../storage/storage.module';
import { IngestionService } from './ingestion.service';
import { RejectedMessagesController } from './rejected-messages.controller';

@Module({
  imports: [StorageModule, RegistryModule, PublishingModule],
  controllers: [RejectedMessagesController],
  providers: [IngestionService],
})
export class IngestionModule {}
