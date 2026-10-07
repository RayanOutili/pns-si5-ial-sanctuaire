import { Controller, Get, ServiceUnavailableException } from '@nestjs/common';
import { MqttService } from '../mqtt/mqtt.service';

// Permet à docker compose et à Traefik de savoir si le ms répond
@Controller('sante')
export class HealthController {
  constructor(private readonly mqtt: MqttService) {}

  @Get()
  check() {
    // en pause le ms ne traite plus rien donc on répond 503 pour que ça se voie
    if (this.mqtt.isPaused()) {
      throw new ServiceUnavailableException({ status: 'paused', service: 'telemetry' });
    }
    return { status: 'ok', service: 'telemetry' };
  }
}
