import configuration from '../config/configuration';
import { loadContract } from '../contracts/load-contract';
import { AttributedMeasurement } from '../ingestion/measurement';
import { suspectMessage, toSuspectMessage } from './suspect-message';

describe('message de mesure suspecte', () => {
  const measurement: AttributedMeasurement = {
    deviceId: 't7',
    quantity: 'water_temperature',
    value: 150,
    unit: '°C',
    recordedAt: new Date('2026-10-09T18:00:00Z'),
    subject: { type: 'enclosure', id: 'bassin-loutres' },
  };

  it('produit un message conforme au contrat partagé avec le backend', () => {
    const validate = loadContract(configuration().contractsDir, 'mesure-suspecte.schema.json');

    const result = validate(toSuspectMessage(measurement, 'hors de la plage du capteur'));

    expect(result).toEqual({ valid: true, value: expect.any(Object) });
  });

  it('est destiné à evenements/mesures-suspectes', () => {
    expect(suspectMessage(measurement, 'hors plage').topic).toBe('evenements/mesures-suspectes');
  });
});
