import { RejectedMessageError } from '../rejected-message.error';
import { translateClimateStation } from './climate-station.translator';
import { measuringRange, translate } from '.';

describe('translateClimateStation', () => {
  it('sépare la température de l\'air et l\'humidité en deux canaux', () => {
    const translation = translateClimateStation({ sn: 'h5', temp: 16.4, hum: 72, time: '2026-11-08T21:00:00Z' });

    expect(translation.device).toBe('h5');
    expect(translation.measurements).toEqual([
      { deviceId: 'h5-t', quantity: 'air_temperature', value: 16.4, unit: '°C', recordedAt: new Date('2026-11-08T21:00:00Z') },
      { deviceId: 'h5-h', quantity: 'air_humidity', value: 72, unit: '%', recordedAt: new Date('2026-11-08T21:00:00Z') },
    ]);
  });

  it('rejette un message incomplet', () => {
    expect(() => translateClimateStation({ sn: 'h5', temp: 16.4 })).toThrow(RejectedMessageError);
  });
});

describe('translate', () => {
  it('donne aux capteurs à une seule grandeur un boîtier du même nom', () => {
    const translation = translate('balance', { dev: 'b12', w: 9205, u: 'g', ts: 1791574800 });

    expect(translation.device).toBe('b12');
    expect(translation.measurements).toHaveLength(1);
  });

  it('connaît une plage de mesure par grandeur', () => {
    expect(measuringRange('station-climat', 'air_humidity')).toEqual({ min: 0, max: 100 });
    expect(() => measuringRange('balance', 'air_humidity')).toThrow(RejectedMessageError);
  });
});
