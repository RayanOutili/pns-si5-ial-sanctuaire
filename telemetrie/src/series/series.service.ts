import { BadRequestException, Injectable } from '@nestjs/common';
import type { Subject } from '../registry/sensor-association';
import { AGGREGATES, SeriesStore } from '../storage/series-store.service';
import { KNOWN_QUANTITIES, MAX_POINTS, SeriesRequest } from './series-query';

export interface RawSeriesPoint {
  date: Date;
  valeur: number;
  unite: string;
}

export interface AggregateSeriesPoint {
  date: Date;
  moyenne: number;
  minimum: number;
  maximum: number;
  nombre: number;
  unite: string;
}

export interface LatestPoint {
  grandeur: string;
  valeur: number;
  unite: string;
  date: Date;
  capteur: string;
}

const OVERFLOW = `plus de ${MAX_POINTS} points sur cette fenêtre, réduire la fenêtre ou prendre un pas plus large`;

/** l'historique d'un sujet brut ou agrégé par heure ou par jour */
@Injectable()
export class SeriesService {
  constructor(private readonly store: SeriesStore) {}

  async series(request: SeriesRequest): Promise<RawSeriesPoint[] | AggregateSeriesPoint[]> {
    const { subject, quantity, step, to } = request;
    if (step === 'raw') {
      // un point de plus que le plafond suffit à savoir qu'on le dépasse
      const points = await this.store.raw({
        subject,
        quantity,
        from: request.from,
        to,
        limit: MAX_POINTS + 1,
      });
      if (points.length > MAX_POINTS) throw new BadRequestException(OVERFLOW);
      return points.map((p) => ({ date: p.recordedAt, valeur: p.value, unite: p.unit }));
    }

    // on part du début de la tranche qui contient depuis pour ne pas couper la première
    const { bucketMs } = AGGREGATES[step];
    const from = new Date(Math.floor(request.from.getTime() / bucketMs) * bucketMs);
    if (Math.ceil((to.getTime() - from.getTime()) / bucketMs) > MAX_POINTS) {
      throw new BadRequestException(OVERFLOW);
    }
    const points = await this.store.aggregated(step, {
      subject,
      quantity,
      from,
      to,
      limit: MAX_POINTS,
    });
    return points.map((p) => ({
      date: p.bucket,
      moyenne: p.average,
      minimum: p.minimum,
      maximum: p.maximum,
      nombre: p.count,
      unite: p.unit,
    }));
  }

  // la dernière mesure de chaque grandeur pour le sujet et rien pour celles sans mesure
  async latest(subject: Subject): Promise<LatestPoint[]> {
    const rows = await this.store.latest(subject, KNOWN_QUANTITIES);
    return rows.map((r) => ({
      grandeur: r.quantity,
      valeur: r.value,
      unite: r.unit,
      date: r.recordedAt,
      capteur: r.deviceId,
    }));
  }
}
