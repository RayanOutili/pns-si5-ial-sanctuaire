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
});
