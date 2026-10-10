import { EventEmitter } from 'events';
import { ConfigService } from '@nestjs/config';
import configuration from '../config/configuration';
import { QUIET_PERIOD_MS, SensorDirectory } from './sensor-directory.service';

// faux client MQTT qui accepte tout de suite l'abonnement
class FakeClient extends EventEmitter {
  subscribe = jest.fn((_filter: string, _options: object, callback: (error?: Error) => void) =>
    callback(),
  );
  endAsync = jest.fn();
}

let fakeClient: FakeClient;
jest.mock('mqtt', () => ({
  connect: jest.fn(() => {
    fakeClient = new FakeClient();
    return fakeClient;
  }),
}));

describe('SensorDirectory', () => {
  const config = new ConfigService(configuration());
  let directory: SensorDirectory;

  beforeEach(() => {
    directory = new SensorDirectory(config);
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

  it('n\'est prêt qu\'une fois les associations retenues reçues', async () => {
    jest.useFakeTimers();
    let ready = false;
    directory.onModuleInit();
    void directory.ready().then(() => (ready = true));

    fakeClient.emit('connect');
    fakeClient.emit('message', 'evenements/capteurs/t7', Buffer.from(JSON.stringify(association)));
    await jest.advanceTimersByTimeAsync(QUIET_PERIOD_MS / 2);
    expect(ready).toBe(false);

    await jest.advanceTimersByTimeAsync(QUIET_PERIOD_MS + 100);
    expect(ready).toBe(true);
    expect(directory.find('t7')).toBeDefined();
    jest.useRealTimers();
  });

  it('oublie un capteur quand le message retenu est vidé', () => {
    directory.handle('evenements/capteurs/t7', Buffer.from(JSON.stringify(association)));
    directory.handle('evenements/capteurs/t7', Buffer.alloc(0));

    expect(directory.find('t7')).toBeUndefined();
  });
});
