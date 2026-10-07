import { EventEmitter } from 'events';
import { ConfigService } from '@nestjs/config';
import configuration from '../config/configuration';
import { MqttService } from './mqtt.service';

// faux client MQTT qui garde la fonction de traitement installée par le service
class FakeClient extends EventEmitter {
  handleMessage?: (packet: object, done: () => void) => void;
  connected = true;
  subscribe = jest.fn();
  end = jest.fn();
}

let fakeClient: FakeClient;
jest.mock('mqtt', () => ({
  connect: jest.fn(() => {
    fakeClient = new FakeClient();
    return fakeClient;
  }),
}));

describe('MqttService', () => {
  let service: MqttService;
  const deliver = (topic: string) =>
    new Promise<boolean>((resolve) => {
      const done = jest.fn(() => resolve(true));
      fakeClient.handleMessage?.({ topic, payload: Buffer.from('{}') }, done);
      setTimeout(() => resolve(done.mock.calls.length > 0), 50);
    });

  beforeEach(() => {
    service = new MqttService(new ConfigService(configuration()));
    service.onModuleInit();
  });

  it('acquitte le message une fois traité', async () => {
    service.subscribe('capteurs/#', async () => undefined);

    expect(await deliver('capteurs/sonde-bassin/t7')).toBe(true);
  });

  it('n\'acquitte pas un message dont le traitement échoue et coupe la connexion', async () => {
    service.subscribe('capteurs/#', async () => {
      throw new Error('base indisponible');
    });

    expect(await deliver('capteurs/sonde-bassin/t7')).toBe(false);
    expect(fakeClient.end).toHaveBeenCalledWith(true, expect.any(Function));
  });
});
