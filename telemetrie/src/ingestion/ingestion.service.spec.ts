import { MqttService } from '../mqtt/mqtt.service';
import { MeasurementStore } from '../storage/measurement-store.service';
import { IngestionService } from './ingestion.service';

describe('IngestionService', () => {
  const store = { save: jest.fn().mockResolvedValue(undefined) };
  const service = new IngestionService(
    { subscribe: jest.fn() } as unknown as MqttService,
    store as unknown as MeasurementStore,
  );
  const message = (body: object) => Buffer.from(JSON.stringify(body));

  beforeEach(() => store.save.mockClear());

  it('enregistre la mesure tirée d\'un message de sonde de bassin', async () => {
    const measurement = await service.handle(
      'capteurs/sonde-bassin/t7',
      message({ dev: 't7', v: 2150, u: 'cC', ts: 1759528800 }),
    );

    expect(measurement?.value).toBe(21.5);
    expect(measurement?.quantity).toBe('water_temperature');
    expect(store.save).toHaveBeenCalledWith(measurement);
  });

  it('rejette une valeur incohérente sans l\'enregistrer', async () => {
    const measurement = await service.handle(
      'capteurs/sonde-bassin/t7',
      message({ dev: 't7', v: 8700, u: 'cC', ts: 1759528800 }),
    );

    expect(measurement).toBeUndefined();
    expect(store.save).not.toHaveBeenCalled();
  });

  it('rejette un type de capteur inconnu', async () => {
    expect(await service.handle('capteurs/inconnu/x1', message({ dev: 'x1' }))).toBeUndefined();
  });

  it('rejette un message qui n\'est pas du JSON', async () => {
    expect(
      await service.handle('capteurs/sonde-bassin/t7', Buffer.from('pas du json')),
    ).toBeUndefined();
  });

  it('rejette un message dont le capteur ne correspond pas au topic', async () => {
    const measurement = await service.handle(
      'capteurs/sonde-bassin/t7',
      message({ dev: 't9', v: 2150, u: 'cC', ts: 1759528800 }),
    );

    expect(measurement).toBeUndefined();
  });
});
