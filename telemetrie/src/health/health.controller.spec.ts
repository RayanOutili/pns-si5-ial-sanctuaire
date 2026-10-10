import { ServiceUnavailableException } from '@nestjs/common';
import { Test } from '@nestjs/testing';
import { MqttService } from '../mqtt/mqtt.service';
import { HealthController } from './health.controller';

describe('HealthController', () => {
  const mqtt = { isPaused: jest.fn().mockReturnValue(false) };
  let controller: HealthController;

  beforeEach(async () => {
    const module = await Test.createTestingModule({
      controllers: [HealthController],
      providers: [{ provide: MqttService, useValue: mqtt }],
    }).compile();

    controller = module.get(HealthController);
  });

  it('répond que le ms est en ligne', () => {
    expect(controller.check()).toEqual({ status: 'ok', service: 'telemetry' });
  });

  it('répond 503 quand la consommation est en pause', () => {
    mqtt.isPaused.mockReturnValueOnce(true);

    expect(() => controller.check()).toThrow(ServiceUnavailableException);
  });
});
