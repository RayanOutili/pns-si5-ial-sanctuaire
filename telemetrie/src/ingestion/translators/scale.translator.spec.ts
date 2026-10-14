import { RejectedMessageError } from '../rejected-message.error';
import { translateScale } from './scale.translator';

describe('translateScale', () => {
  it('convertit les grammes en kilogrammes', () => {
    const measurement = translateScale({ dev: 'b12', w: 9205, u: 'g', ts: 1791574800 });

    expect(measurement).toEqual({
      deviceId: 'b12',
      quantity: 'weight',
      value: 9.205,
      unit: 'kg',
      recordedAt: new Date(1791574800 * 1000),
    });
  });

  it('rejette un message incomplet', () => {
    expect(() => translateScale({ dev: 'b12', w: 9205 })).toThrow(RejectedMessageError);
  });

  it('rejette une unité inconnue', () => {
    expect(() => translateScale({ dev: 'b12', w: 20, u: 'lb', ts: 1791574800 })).toThrow('unité inconnue');
  });
});
