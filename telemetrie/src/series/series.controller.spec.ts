import { BadRequestException } from '@nestjs/common';
import { SeriesController } from './series.controller';
import { SeriesService } from './series.service';

describe('SeriesController', () => {
  const service = {
    series: jest.fn().mockResolvedValue([]),
    latest: jest.fn().mockResolvedValue([]),
  };
  const controller = new SeriesController(service as unknown as SeriesService);
  const query = {
    type: 'enclosure',
    id: 'bassin-loutres',
    grandeur: 'water_temperature',
    depuis: '2026-10-01',
    jusqua: '2026-10-08',
    pas: 'jour',
  };

  beforeEach(() => {
    service.series.mockClear();
    service.latest.mockClear();
  });

  it('transmet la requête validée au service', async () => {
    await controller.list(query);

    expect(service.series).toHaveBeenCalledWith({
      subject: { type: 'enclosure', id: 'bassin-loutres' },
      quantity: 'water_temperature',
      step: 'day',
      from: new Date('2026-10-01T00:00:00Z'),
      to: new Date('2026-10-08T00:00:00Z'),
    });
  });

  it('refuse une requête invalide sans appeler le service', () => {
    expect(() => controller.list({ ...query, pas: 'minute' })).toThrow(BadRequestException);
    expect(() => controller.list({})).toThrow(BadRequestException);
    expect(service.series).not.toHaveBeenCalled();
  });

  it('renvoie la dernière mesure de chaque grandeur du sujet', async () => {
    await controller.latest({ type: 'animal', id: 'loutre-1' });

    expect(service.latest).toHaveBeenCalledWith({ type: 'animal', id: 'loutre-1' });
  });

  it('refuse la route derniere sans sujet', () => {
    expect(() => controller.latest({ type: 'animal' })).toThrow('paramètres manquants : id');
    expect(service.latest).not.toHaveBeenCalled();
  });
});
