import { MqttService } from '../mqtt/mqtt.service';
import { IngestionService } from './ingestion.service';

describe('IngestionService', () => {
  const service = new IngestionService({ subscribe: jest.fn() } as unknown as MqttService);
  const message = (body: object) => Buffer.from(JSON.stringify(body));

  it('transforme un message de sonde de bassin en mesure', () => {
    const measurement = service.handle(
      'capteurs/sonde-bassin/t7',
      message({ dev: 't7', v: 2150, u: 'cC', ts: 1759528800 }),
    );

    expect(measurement?.value).toBe(21.5);
    expect(measurement?.quantity).toBe('water_temperature');
  });

  it('rejette une valeur incohérente', () => {
    const measurement = service.handle(
      'capteurs/sonde-bassin/t7',
      message({ dev: 't7', v: 8700, u: 'cC', ts: 1759528800 }),
    );

    expect(measurement).toBeUndefined();
  });

  it('rejette un type de capteur inconnu', () => {
    expect(service.handle('capteurs/inconnu/x1', message({ dev: 'x1' }))).toBeUndefined();
  });

  it('rejette un message qui n\'est pas du JSON', () => {
    expect(service.handle('capteurs/sonde-bassin/t7', Buffer.from('pas du json'))).toBeUndefined();
  });

  it('rejette un message dont le capteur ne correspond pas au topic', () => {
    const measurement = service.handle(
      'capteurs/sonde-bassin/t7',
      message({ dev: 't9', v: 2150, u: 'cC', ts: 1759528800 }),
    );

    expect(measurement).toBeUndefined();
  });
});
