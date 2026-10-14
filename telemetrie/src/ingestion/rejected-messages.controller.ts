import { BadRequestException, Controller, Get, Query } from '@nestjs/common';
import { RejectionKind } from './rejected-message.error';
import { RejectedMessageStore } from '../storage/rejected-message-store.service';

export const DEFAULT_LIMIT = 50;
export const MAX_LIMIT = 500;
const KINDS: RejectionKind[] = [
  'unreadable',
  'unknown_sensor',
  'inconsistent',
  'out_of_sensor_range',
];

/**
 * les derniers messages rejetés pour comprendre un capteur qui se tait ou qui dérive
 * elle ne passe pas par Traefik donc le front n'y a pas accès
 */
@Controller('rejets')
export class RejectedMessagesController {
  constructor(private readonly rejects: RejectedMessageStore) {}

  @Get()
  list(@Query('limite') limit?: string, @Query('type') kind?: string) {
    const take = limit === undefined ? DEFAULT_LIMIT : Number(limit);
    if (!Number.isInteger(take) || take < 1 || take > MAX_LIMIT) {
      throw new BadRequestException(`limite doit être un entier entre 1 et ${MAX_LIMIT}`);
    }
    if (kind !== undefined && !KINDS.includes(kind as RejectionKind)) {
      throw new BadRequestException(`type inconnu, valeurs possibles ${KINDS.join(' ')}`);
    }
    return this.rejects.latest(take, kind as RejectionKind | undefined);
  }
}
