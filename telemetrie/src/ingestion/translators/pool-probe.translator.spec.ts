import { RejectedMessageError } from '../rejected-message.error';
import { translatePoolProbe } from './pool-probe.translator';

describe('translatePoolProbe', () => {
  it('convertit les centièmes de degré en degrés', () => {
    const measurement = translatePoolProbe({ dev: 't7', v: 2480, u: 'cC', ts: 1759528800 });

    expect(measurement).toEqual({
      deviceId: 't7',
      quantity: 'water_temperature',
      value: 24.8,
      unit: '°C',
      recordedAt: new Date('2025-10-03T22:00:00Z'),
    });
  });

  it('rejette un message incomplet', () => {
    expect(() => translatePoolProbe({ dev: 't7', v: 2480 })).toThrow(RejectedMessageError);
    expect(() => translatePoolProbe(null)).toThrow(RejectedMessageError);
  });

  it('rejette une unité inconnue', () => {
    expect(() => translatePoolProbe({ dev: 't7', v: 2480, u: 'F', ts: 1759528800 })).toThrow(
      'unité inconnue',
    );
  });
});
