import { ConfigService } from '@nestjs/config';
import configuration from '../config/configuration';
import { MqttService } from '../mqtt/mqtt.service';
import { SensorDirectory } from './sensor-directory.service';

describe('SensorDirectory', () => {
  const config = new ConfigService(configuration());
  let directory: SensorDirectory;

  beforeEach(() => {
    directory = new SensorDirectory({ subscribe: jest.fn() } as unknown as MqttService, config);
  });

  const association = {
    deviceId: 't7',
    quantity: 'water_temperature',
    subject: { type: 'enclosure', id: 'bassin-loutres' },
  };

  it('retient une association conforme au contrat', () => {
    directory.handle('evenements/capteurs/t7', Buffer.from(JSON.stringify(association)));

    expect(directory.find('t7')?.subject).toEqual({ type: 'enclosure', id: 'bassin-loutres' });
  });

  it('ignore une association qui ne respecte pas le contrat', () => {
    const invalid = { ...association, subject: { type: 'voiture', id: 'x' } };
    directory.handle('evenements/capteurs/t7', Buffer.from(JSON.stringify(invalid)));

    expect(directory.find('t7')).toBeUndefined();
  });

  it('oublie un capteur quand le message retenu est vidé', () => {
    directory.handle('evenements/capteurs/t7', Buffer.from(JSON.stringify(association)));
    directory.handle('evenements/capteurs/t7', Buffer.alloc(0));

    expect(directory.find('t7')).toBeUndefined();
  });
});
