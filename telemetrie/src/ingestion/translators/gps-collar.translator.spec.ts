import { RejectedMessageError } from '../rejected-message.error';
import { translateGpsCollar } from './gps-collar.translator';

describe('translateGpsCollar', () => {
  const point = { dev: 'g8', lat: 43.61562, lon: 7.07193, sat: 7, utc: '2026-11-08T21:00:00Z' };

  it('sépare la latitude et la longitude en deux canaux du collier', () => {
    const translation = translateGpsCollar(point);

    expect(translation.device).toBe('g8');
    expect(translation.measurements.map((m) => [m.deviceId, m.quantity, m.value])).toEqual([
      ['g8-lat', 'latitude', 43.61562],
      ['g8-lon', 'longitude', 7.07193],
    ]);
  });

  it('rejette un point pris avec trop peu de satellites', () => {
    expect(() => translateGpsCollar({ ...point, sat: 2 })).toThrow('sans point fiable');
  });

  it('rejette un message incomplet', () => {
    expect(() => translateGpsCollar({ dev: 'g8', lat: 43.6 })).toThrow(RejectedMessageError);
  });
});
