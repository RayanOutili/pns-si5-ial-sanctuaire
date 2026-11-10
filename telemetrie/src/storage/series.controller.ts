import { BadRequestException, Controller, Get, Header, Query } from '@nestjs/common';
import { MeasurementStore } from './measurement-store.service';
import { LatestMeasurement, SeriesPoint } from './series.dto';

/**
 * Expose les séries temporelles de mesures agrégées et les dernières mesures.
 * Appelé par le backend (tableaux de bord / pilotage).
 */
@Controller('series')
export class SeriesController {
  constructor(private readonly store: MeasurementStore) {}

  @Get()
  @Header('Cache-Control', 'no-cache, no-store, must-revalidate')
  async getSeries(
    @Query('type') type?: string,
    @Query('id') id?: string,
    @Query('grandeur') quantity?: string,
    @Query('depuis') since?: string,
    @Query('jusqua') until?: string,
    @Query('pas') step?: string,
  ): Promise<SeriesPoint[]> {
    if (!type || !id || !quantity || !since || !until) {
      throw new BadRequestException('type, id, grandeur, depuis et jusqua sont requis');
    }
    const sinceDate = new Date(since);
    const untilDate = new Date(until);
    if (isNaN(sinceDate.getTime()) || isNaN(untilDate.getTime())) {
      throw new BadRequestException('depuis et jusqua doivent être des dates ISO valides');
    }
    return this.store.series(type, id, quantity, sinceDate, untilDate, step ?? 'jour');
  }

  @Get('derniere')
  @Header('Cache-Control', 'no-cache, no-store, must-revalidate')
  async getLatest(
    @Query('type') type?: string,
    @Query('id') id?: string,
  ): Promise<LatestMeasurement[]> {
    if (!type || !id) {
      throw new BadRequestException('type et id sont requis');
    }
    return this.store.latest(type, id);
  }
}
