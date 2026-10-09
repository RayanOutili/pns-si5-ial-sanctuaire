import { Module } from '@nestjs/common';
import { StorageModule } from '../storage/storage.module';
import { OutboxRelay } from './outbox-relay.service';

@Module({
  imports: [StorageModule],
  providers: [OutboxRelay],
  exports: [OutboxRelay],
})
export class PublishingModule {}
