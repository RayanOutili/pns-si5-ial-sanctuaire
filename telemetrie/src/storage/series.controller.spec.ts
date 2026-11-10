import { BadRequestException } from '@nestjs/common';
import { MeasurementStore } from './measurement-store.service';
import { SeriesController } from './series.controller';

describe('SeriesController', () => {
  const store = {
    series: jest.fn().mockResolvedValue([]),
    latest: jest.fn().mockResolvedValue([]),
  };
  const controller = new SeriesController(store as unknown as MeasurementStore);

  beforeEach(() => {
    store.series.mockClear();
    store.latest.mockClear();
  });

  it('renvoie les séries pour des paramètres valides', async () => {
    await controller.getSeries(
      'animal',
      'nayla',
      'weight',
      '2026-10-01T00:00:00.000Z',
      '2026-10-31T00:00:00.000Z',
      'jour',
    );

    expect(store.series).toHaveBeenCalledWith(
      'animal',
      'nayla',
      'weight',
      new Date('2026-10-01T00:00:00.000Z'),
      new Date('2026-10-31T00:00:00.000Z'),
      'jour',
    );
  });

  it('rejette une requête avec paramètre manquant', async () => {
    await expect(
      controller.getSeries('animal', 'nayla', 'weight', '2026-10-01T00:00:00.000Z', ''),
    ).rejects.toThrow(BadRequestException);
  });

  it('rejette une requête avec date invalide', async () => {
    await expect(
      controller.getSeries('animal', 'nayla', 'weight', 'pas-une-date', '2026-10-31T00:00:00.000Z'),
    ).rejects.toThrow(BadRequestException);
  });

  it('renvoie les dernières mesures pour un sujet', async () => {
    await controller.getLatest('animal', 'nayla');

    expect(store.latest).toHaveBeenCalledWith('animal', 'nayla');
  });

  it('rejette getLatest sans type ou sans id', async () => {
    await expect(controller.getLatest('', 'nayla')).rejects.toThrow(BadRequestException);
    await expect(controller.getLatest('animal', '')).rejects.toThrow(BadRequestException);
  });
});
