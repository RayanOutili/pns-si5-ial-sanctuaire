import { RejectedMessageError } from '../rejected-message.error';
import { translateBeacon } from './beacon.translator';

describe('translateBeacon', () => {
  it('donne 1 quand la passerelle capte la balise', () => {
    expect(translateBeacon({ beacon: 'bl2', inRange: true, rssi: -71, at: '2026-11-08T21:00:00Z' })).toEqual({
      deviceId: 'bl2',
      quantity: 'presence',
      value: 1,
      unit: 'état',
      recordedAt: new Date('2026-11-08T21:00:00Z'),
    });
  });

  it('donne 0 quand la balise n\'est plus captée', () => {
    expect(translateBeacon({ beacon: 'bl2', inRange: false, at: '2026-11-08T21:00:00Z' }).value).toBe(0);
  });

  it('rejette un message sans état', () => {
    expect(() => translateBeacon({ beacon: 'bl2', at: '2026-11-08T21:00:00Z' })).toThrow(RejectedMessageError);
  });
});
