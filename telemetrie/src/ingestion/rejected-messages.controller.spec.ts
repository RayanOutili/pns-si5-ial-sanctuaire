import { BadRequestException } from '@nestjs/common';
import { RejectedMessageStore } from '../storage/rejected-message-store.service';
import { DEFAULT_LIMIT, RejectedMessagesController } from './rejected-messages.controller';

describe('RejectedMessagesController', () => {
  const store = { latest: jest.fn().mockResolvedValue([]) };
  const controller = new RejectedMessagesController(store as unknown as RejectedMessageStore);

  beforeEach(() => store.latest.mockClear());

  it('renvoie les derniers rejets avec une limite par défaut', async () => {
    await controller.list();

    expect(store.latest).toHaveBeenCalledWith(DEFAULT_LIMIT, undefined);
  });

  it('filtre sur un type de rejet', async () => {
    await controller.list('10', 'unknown_sensor');

    expect(store.latest).toHaveBeenCalledWith(10, 'unknown_sensor');
  });

  it('refuse une limite ou un type invalide', () => {
    expect(() => controller.list('0')).toThrow(BadRequestException);
    expect(() => controller.list('abc')).toThrow(BadRequestException);
    expect(() => controller.list('10', 'voiture')).toThrow(BadRequestException);
  });
});
