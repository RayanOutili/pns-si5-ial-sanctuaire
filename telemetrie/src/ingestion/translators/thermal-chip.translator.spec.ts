import { RejectedMessageError } from '../rejected-message.error';
import { measuringRange } from '.';
import { translateThermalChip } from './thermal-chip.translator';

describe('translateThermalChip', () => {
  it('convertit les dixièmes de degré en degrés', () => {
    expect(translateThermalChip({ chip: 'c21', dC: 384, ts: 1791574800 })).toEqual({
      deviceId: 'c21',
      quantity: 'body_temperature',
      value: 38.4,
      unit: '°C',
      recordedAt: new Date(1791574800 * 1000),
    });
  });

  it('rejette une lecture incomplète', () => {
    expect(() => translateThermalChip({ chip: 'c21', dC: 384 })).toThrow(RejectedMessageError);
  });

  it('ne sait lire qu\'entre 25 et 45 °C comme la puce du fabricant', () => {
    expect(measuringRange('puce-thermique', 'body_temperature')).toEqual({ min: 25, max: 45 });
  });
});
