import configuration from '../config/configuration';
import { loadContract } from '../contracts/load-contract';
import { AttributedMeasurement } from '../ingestion/measurement';
import { measurementMessage, toMeasurementMessage } from './measurement-message';

describe('message de mesure', () => {
  const measurement: AttributedMeasurement = {
    deviceId: 't7',
    quantity: 'water_temperature',
    value: 24.8,
    unit: '°C',
    recordedAt: new Date('2026-10-04T12:00:00Z'),
    subject: { type: 'enclosure', id: 'bassin-loutres' },
  };

  it('produit un message conforme au contrat partagé avec le backend', () => {
    const validate = loadContract(configuration().contractsDir, 'mesure.schema.json');

    const result = validate(toMeasurementMessage(measurement));

    expect(result).toEqual({ valid: true, value: expect.any(Object) });
  });

  it('est destiné à evenements/mesures', () => {
    const message = measurementMessage(measurement);

    expect(message.topic).toBe('evenements/mesures');
    expect(JSON.parse(message.payload)).toEqual(toMeasurementMessage(measurement));
  });

  it('accepte le poids et l\'état d\'une porte dans le contrat', () => {
    const validate = loadContract(configuration().contractsDir, 'mesure.schema.json');
    const weight = { ...measurement, quantity: 'weight' as const, value: 9.2, unit: 'kg' };
    const door = { ...measurement, quantity: 'door_state' as const, value: 1, unit: 'état' };

    expect(validate(toMeasurementMessage(weight)).valid).toBe(true);
    expect(validate(toMeasurementMessage(door)).valid).toBe(true);
  });
});
