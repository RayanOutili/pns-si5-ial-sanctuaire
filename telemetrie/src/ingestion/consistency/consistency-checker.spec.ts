import { Measurement } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';
import { checkConsistency, checkSensorRange } from './consistency-checker';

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

  it('accepte une valeur extrême mais lisible qui sera jugée par la plage du capteur', () => {
    expect(() => checkConsistency(measurement(), now)).not.toThrow();
    expect(() => checkConsistency(measurement({ value: 87 }), now)).not.toThrow();
  });

  it('rejette une valeur non numérique', () => {
    expect(() => checkConsistency(measurement({ value: NaN }), now)).toThrow(RejectedMessageError);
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

  describe('plage de mesure du capteur', () => {
    const range = { min: -20, max: 100 };

    it('laisse passer une valeur que le capteur sait mesurer même très éloignée de la normale', () => {
      expect(checkSensorRange(measurement({ value: 87 }), range)).toBeUndefined();
      expect(checkSensorRange(measurement({ value: 100 }), range)).toBeUndefined();
    });

    it('explique en clair une valeur hors de la plage du capteur', () => {
      expect(checkSensorRange(measurement({ value: 150 }), range)).toContain(
        'hors de la plage de mesure du capteur t7',
      );
      expect(checkSensorRange(measurement({ value: -40 }), range)).toContain('à vérifier sur place');
    });
  });
});
