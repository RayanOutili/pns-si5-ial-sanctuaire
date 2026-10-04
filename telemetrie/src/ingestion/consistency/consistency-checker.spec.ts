import { Measurement } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';
import { checkConsistency } from './consistency-checker';

describe('checkConsistency', () => {
  const now = new Date('2026-10-04T12:00:00Z');
  const measurement = (overrides: Partial<Measurement> = {}): Measurement => ({
    deviceId: 't7',
    quantity: 'water_temperature',
    value: 21.5,
    unit: '°C',
    recordedAt: now,
    ...overrides,
  });

  it('accepte une valeur dans les bornes', () => {
    expect(() => checkConsistency(measurement(), now)).not.toThrow();
    expect(() => checkConsistency(measurement({ value: 0 }), now)).not.toThrow();
    expect(() => checkConsistency(measurement({ value: 40 }), now)).not.toThrow();
  });

  it('rejette une valeur hors des bornes', () => {
    expect(() => checkConsistency(measurement({ value: 87 }), now)).toThrow(RejectedMessageError);
    expect(() => checkConsistency(measurement({ value: -3 }), now)).toThrow('hors des bornes');
  });

  it('rejette une valeur non numérique', () => {
    expect(() => checkConsistency(measurement({ value: NaN }), now)).toThrow('non numérique');
  });

  it('tolère quelques minutes d\'avance sur l\'horloge du capteur', () => {
    const inTwoMinutes = new Date(now.getTime() + 2 * 60 * 1000);
    expect(() => checkConsistency(measurement({ recordedAt: inTwoMinutes }), now)).not.toThrow();
  });

  it('rejette une mesure datée dans le futur', () => {
    const tomorrow = new Date(now.getTime() + 24 * 60 * 60 * 1000);
    expect(() => checkConsistency(measurement({ recordedAt: tomorrow }), now)).toThrow('futur');
  });
});
