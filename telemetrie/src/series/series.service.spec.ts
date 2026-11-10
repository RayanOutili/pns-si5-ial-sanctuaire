import { BadRequestException } from '@nestjs/common';
import { SeriesStore } from '../storage/series-store.service';
import { KNOWN_QUANTITIES, MAX_POINTS, SeriesRequest } from './series-query';
import { SeriesService } from './series.service';

describe('SeriesService', () => {
  const store = {
    raw: jest.fn(),
    aggregated: jest.fn(),
    latest: jest.fn(),
  };
  const service = new SeriesService(store as unknown as SeriesStore);
  const subject = { type: 'animal', id: 'loutre-1' } as const;
  const request = (step: SeriesRequest['step'], from: string, to: string): SeriesRequest => ({
    subject,
    quantity: 'weight',
    step,
    from: new Date(from),
    to: new Date(to),
  });

  beforeEach(() => {
    store.raw.mockReset().mockResolvedValue([]);
    store.aggregated.mockReset().mockResolvedValue([]);
    store.latest.mockReset().mockResolvedValue([]);
  });

  describe('pas brut', () => {
    it('renvoie les mesures telles quelles dans le vocabulaire de l\'api', async () => {
      store.raw.mockResolvedValue([
        { recordedAt: new Date('2026-10-01T08:00:00Z'), value: 4.2, unit: 'kg' },
        { recordedAt: new Date('2026-10-01T09:00:00Z'), value: 4.3, unit: 'kg' },
      ]);

      const points = await service.series(
        request('raw', '2026-10-01T00:00:00Z', '2026-10-02T00:00:00Z'),
      );

      expect(points).toEqual([
        { date: new Date('2026-10-01T08:00:00Z'), valeur: 4.2, unite: 'kg' },
        { date: new Date('2026-10-01T09:00:00Z'), valeur: 4.3, unite: 'kg' },
      ]);
      expect(store.raw).toHaveBeenCalledWith({
        subject,
        quantity: 'weight',
        from: new Date('2026-10-01T00:00:00Z'),
        to: new Date('2026-10-02T00:00:00Z'),
        limit: MAX_POINTS + 1,
      });
    });

    it('accepte exactement le plafond de points', async () => {
      store.raw.mockResolvedValue(rawPoints(MAX_POINTS));

      const points = await service.series(
        request('raw', '2026-10-01T00:00:00Z', '2026-10-02T00:00:00Z'),
      );

      expect(points).toHaveLength(MAX_POINTS);
    });

    it('refuse au-delà du plafond avec un message clair', async () => {
      store.raw.mockResolvedValue(rawPoints(MAX_POINTS + 1));

      const call = service.series(request('raw', '2026-10-01T00:00:00Z', '2026-10-02T00:00:00Z'));

      await expect(call).rejects.toThrow(BadRequestException);
      await expect(call).rejects.toThrow(`plus de ${MAX_POINTS} points`);
    });
  });

  describe('pas heure ou jour', () => {
    it('renvoie moyenne minimum maximum et nombre par tranche', async () => {
      store.aggregated.mockResolvedValue([
        {
          bucket: new Date('2026-10-01T08:00:00Z'),
          unit: 'kg',
          average: 4.25,
          minimum: 4.2,
          maximum: 4.3,
          count: 2,
        },
      ]);

      const points = await service.series(
        request('hour', '2026-10-01T08:00:00Z', '2026-10-01T10:00:00Z'),
      );

      expect(points).toEqual([
        {
          date: new Date('2026-10-01T08:00:00Z'),
          moyenne: 4.25,
          minimum: 4.2,
          maximum: 4.3,
          nombre: 2,
          unite: 'kg',
        },
      ]);
    });

    it('aligne le début sur la tranche qui contient depuis', async () => {
      await service.series(request('hour', '2026-10-01T08:47:12Z', '2026-10-01T10:00:00Z'));
      await service.series(request('day', '2026-10-01T08:47:12Z', '2026-10-03T00:00:00Z'));

      expect(store.aggregated.mock.calls[0]).toEqual([
        'hour',
        expect.objectContaining({ from: new Date('2026-10-01T08:00:00Z') }),
      ]);
      expect(store.aggregated.mock.calls[1]).toEqual([
        'day',
        expect.objectContaining({ from: new Date('2026-10-01T00:00:00Z') }),
      ]);
    });

    it('refuse sans interroger la base une fenêtre qui dépasse le plafond de tranches', async () => {
      const call = service.series(request('hour', '2026-01-01T00:00:00Z', '2026-12-31T00:00:00Z'));

      await expect(call).rejects.toThrow(BadRequestException);
      expect(store.aggregated).not.toHaveBeenCalled();
    });

    it('accepte une année entière au pas jour', async () => {
      await service.series(request('day', '2026-01-01T00:00:00Z', '2027-01-01T00:00:00Z'));

      expect(store.aggregated).toHaveBeenCalledTimes(1);
    });
  });

  describe('latest', () => {
    it('demande toutes les grandeurs connues et traduit le résultat', async () => {
      store.latest.mockResolvedValue([
        {
          quantity: 'weight',
          value: 4.3,
          unit: 'kg',
          recordedAt: new Date('2026-10-01T09:00:00Z'),
          deviceId: 'balance-1',
        },
      ]);

      const result = await service.latest(subject);

      expect(store.latest).toHaveBeenCalledWith(subject, KNOWN_QUANTITIES);
      expect(KNOWN_QUANTITIES).toContain('weight');
      expect(result).toEqual([
        {
          grandeur: 'weight',
          valeur: 4.3,
          unite: 'kg',
          date: new Date('2026-10-01T09:00:00Z'),
          capteur: 'balance-1',
        },
      ]);
    });
  });
});

function rawPoints(count: number) {
  return Array.from({ length: count }, (_, i) => ({
    recordedAt: new Date(Date.UTC(2026, 9, 1) + i * 1000),
    value: 4,
    unit: 'kg',
  }));
}
