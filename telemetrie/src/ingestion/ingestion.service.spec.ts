import { MqttService } from '../mqtt/mqtt.service';
import { OutboxRelay } from '../publishing/outbox-relay.service';
import { SensorDirectory } from '../registry/sensor-directory.service';
import { MeasurementStore } from '../storage/measurement-store.service';
import { IngestionService } from './ingestion.service';

describe('IngestionService', () => {
  const store = { save: jest.fn().mockResolvedValue(true) };
  const directory = {
    find: jest.fn((deviceId: string) =>
      deviceId === 't7'
        ? {
            deviceId: 't7',
            quantity: 'water_temperature',
            subject: { type: 'enclosure', id: 'bassin-loutres' },
          }
        : undefined,
    ),
  };
  const relay = { kick: jest.fn().mockResolvedValue(undefined) };
  const service = new IngestionService(
    { subscribe: jest.fn() } as unknown as MqttService,
    store as unknown as MeasurementStore,
    directory as unknown as SensorDirectory,
    relay as unknown as OutboxRelay,
  );
  const message = (body: object) => Buffer.from(JSON.stringify(body));

  beforeEach(() => {
    store.save.mockClear();
    relay.kick.mockClear();
  });

  it('enregistre la mesure rattachée à son sujet avec son message pour le backend', async () => {
    const measurement = await service.handle(
      'capteurs/sonde-bassin/t7',
      message({ dev: 't7', v: 2150, u: 'cC', ts: 1759528800 }),
    );

    expect(measurement?.value).toBe(21.5);
    expect(measurement?.subject).toEqual({ type: 'enclosure', id: 'bassin-loutres' });
    expect(store.save).toHaveBeenCalledWith(measurement, {
      topic: 'evenements/mesures',
      payload: expect.stringContaining('bassin-loutres'),
    });
    expect(relay.kick).toHaveBeenCalled();
  });

  it('rejette la mesure d\'un capteur inconnu du registre', async () => {
    const measurement = await service.handle(
      'capteurs/sonde-bassin/t9',
      message({ dev: 't9', v: 2150, u: 'cC', ts: 1759528800 }),
    );

    expect(measurement).toBeUndefined();
    expect(store.save).not.toHaveBeenCalled();
    expect(relay.kick).not.toHaveBeenCalled();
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

  it('laisse remonter un échec d\'enregistrement pour que le message ne soit pas acquitté', async () => {
    store.save.mockRejectedValueOnce(new Error('base indisponible'));

    await expect(
      service.handle(
        'capteurs/sonde-bassin/t7',
        message({ dev: 't7', v: 2150, u: 'cC', ts: 1759528800 }),
      ),
    ).rejects.toThrow('base indisponible');
    expect(relay.kick).not.toHaveBeenCalled();
  });
});
