import configuration from '../config/configuration';
import { loadContract } from '../contracts/load-contract';
import { AttributedMeasurement } from '../ingestion/measurement';
import { MqttService } from '../mqtt/mqtt.service';
import { MeasurementPublisher, toMeasurementMessage } from './measurement-publisher.service';

describe('MeasurementPublisher', () => {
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

  it('publie sur evenements/mesures en QoS 1', async () => {
    const mqtt = { publish: jest.fn().mockResolvedValue(undefined) };
    await new MeasurementPublisher(mqtt as unknown as MqttService).publish(measurement);

    expect(mqtt.publish).toHaveBeenCalledWith('evenements/mesures', expect.any(String), { qos: 1 });
  });
});
