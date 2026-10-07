import { EventEmitter } from 'events';
import { ConfigService } from '@nestjs/config';
import configuration from '../config/configuration';
import { MqttService, RETRY_DELAY_MS } from './mqtt.service';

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
    service.start();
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
    expect(service.isPaused()).toBe(true);
  });

  it('ne reprend qu\'une fois la condition de reprise vraie', async () => {
    let storeIsBack = false;
    service.resumeWhen(async () => storeIsBack);
    service.subscribe('capteurs/#', async () => {
      throw new Error('base indisponible');
    });
    await deliver('capteurs/sonde-bassin/t7');
    const brokenClient = fakeClient;

    jest.useFakeTimers();
    brokenClient.end.mock.calls[0][1]();
    await jest.advanceTimersByTimeAsync(RETRY_DELAY_MS);
    expect(service.isPaused()).toBe(true);
    expect(fakeClient).toBe(brokenClient);

    storeIsBack = true;
    await jest.advanceTimersByTimeAsync(RETRY_DELAY_MS);
    expect(service.isPaused()).toBe(false);
    expect(fakeClient).not.toBe(brokenClient);
    jest.useRealTimers();
  });
});
