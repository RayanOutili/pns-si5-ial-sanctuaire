import { RejectedMessageError } from '../rejected-message.error';
import { translateDoor } from './door.translator';

describe('translateDoor', () => {
  it('ramène une porte ouverte à 1 et une porte fermée à 0', () => {
    const opened = translateDoor({ id: 'p3', etat: 'ouverte', horodatage: '2026-10-10T18:00:00Z' });
    const closed = translateDoor({ id: 'p3', etat: 'fermee', horodatage: '2026-10-10T18:20:00Z' });

    expect(opened).toEqual({
      deviceId: 'p3',
      quantity: 'door_state',
      value: 1,
      unit: 'état',
      recordedAt: new Date('2026-10-10T18:00:00Z'),
    });
    expect(closed.value).toBe(0);
  });

  it('rejette un état inconnu', () => {
    expect(() => translateDoor({ id: 'p3', etat: 'entrouverte', horodatage: '2026-10-10T18:00:00Z' })).toThrow(
      'état de porte inconnu',
    );
  });

  it('rejette un message incomplet', () => {
    expect(() => translateDoor({ id: 'p3' })).toThrow(RejectedMessageError);
  });
});
