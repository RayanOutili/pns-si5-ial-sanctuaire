import { Controller, Get } from '@nestjs/common';

// Permet à docker compose et à Traefik de savoir si le ms répond
@Controller('sante')
export class HealthController {
  @Get()
  check() {
    return { status: 'ok', service: 'telemetry' };
  }
}
