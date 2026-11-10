import { ConfigService } from '@nestjs/config';
import configuration from '../config/configuration';
import { MqttService } from '../mqtt/mqtt.service';
import { HeartbeatService } from './heartbeat.service';

describe('HeartbeatService', () => {
  let mqtt: { publish: jest.Mock; isPaused: jest.Mock };
  let service: HeartbeatService;

  const create = (env: Record<string, unknown> = {}) =>
    new HeartbeatService(
      mqtt as unknown as MqttService,
      new ConfigService({ ...configuration(), ...env }),
    );

  beforeEach(() => {
    jest.useFakeTimers();
    jest.setSystemTime(new Date('2026-10-18T10:00:00Z'));
    mqtt = { publish: jest.fn().mockResolvedValue(undefined), isPaused: jest.fn().mockReturnValue(false) };
    service = create();
  });

  afterEach(() => {
    service.onModuleDestroy();
    jest.useRealTimers();
  });

  it('publie un battement toutes les 30 secondes par défaut', async () => {
    service.onApplicationBootstrap();

    await jest.advanceTimersByTimeAsync(29_000);
    expect(mqtt.publish).not.toHaveBeenCalled();

    await jest.advanceTimersByTimeAsync(1_000);
    expect(mqtt.publish).toHaveBeenCalledTimes(1);
    await jest.advanceTimersByTimeAsync(30_000);
    expect(mqtt.publish).toHaveBeenCalledTimes(2);
  });

  it('publie sur evenements/telemetrie/vie en qualité 0', async () => {
    await service.beat();

    const [topic, payload, options] = mqtt.publish.mock.calls[0];
    expect(topic).toBe('evenements/telemetrie/vie');
    expect(JSON.parse(payload)).toEqual({ service: 'telemetry', sentAt: '2026-10-18T10:00:00.000Z' });
    expect(options).toEqual({ qos: 0 });
  });

  it('respecte la durée configurée', async () => {
    service = create({ heartbeat: { intervalSeconds: 5 } });
    service.onApplicationBootstrap();

    await jest.advanceTimersByTimeAsync(10_000);

    expect(mqtt.publish).toHaveBeenCalledTimes(2);
  });

  it('la durée vient de HEARTBEAT_INTERVAL_SECONDS et retombe sur 30 si elle est invalide', () => {
    process.env.HEARTBEAT_INTERVAL_SECONDS = '12';
    expect(configuration().heartbeat.intervalSeconds).toBe(12);
    process.env.HEARTBEAT_INTERVAL_SECONDS = 'abc';
    expect(configuration().heartbeat.intervalSeconds).toBe(30);
    process.env.HEARTBEAT_INTERVAL_SECONDS = '0';
    expect(configuration().heartbeat.intervalSeconds).toBe(30);
    delete process.env.HEARTBEAT_INTERVAL_SECONDS;
    expect(configuration().heartbeat.intervalSeconds).toBe(30);
  });

  it('se tait quand le ms est en pause pour que le backend le voie', async () => {
    mqtt.isPaused.mockReturnValue(true);

    await service.beat();

    expect(mqtt.publish).not.toHaveBeenCalled();
  });

  it('survit à une publication impossible', async () => {
    mqtt.publish.mockRejectedValue(new Error('No connection to broker'));

    await expect(service.beat()).resolves.toBeUndefined();
  });

  it('arrête ses battements à l\'arrêt du ms', async () => {
    service.onApplicationBootstrap();
    service.onModuleDestroy();

    await jest.advanceTimersByTimeAsync(120_000);

    expect(mqtt.publish).not.toHaveBeenCalled();
  });
});
