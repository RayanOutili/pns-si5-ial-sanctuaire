import { Controller, Get, Query } from '@nestjs/common';
import { parseSeriesQuery, parseSubject } from './series-query';
import { SeriesService } from './series.service';

/**
 * l'historique des mesures pour les courbes et les tendances
 * elle ne passe pas par Traefik donc seul le backend y a accès
 */
@Controller('series')
export class SeriesController {
  constructor(private readonly series: SeriesService) {}

  @Get()
  list(@Query() query: Record<string, unknown>) {
    return this.series.series(parseSeriesQuery(query));
  }

  // déclarée comme route à part donc jamais prise pour un paramètre de /series
  @Get('derniere')
  latest(@Query() query: Record<string, unknown>) {
    return this.series.latest(parseSubject(query));
  }
}
