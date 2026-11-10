import { BadRequestException } from '@nestjs/common';
import { MAX_RAW_WINDOW_MS, parseSeriesQuery, parseSubject } from './series-query';

const valid = {
  type: 'animal',
  id: 'loutre-1',
  grandeur: 'weight',
  depuis: '2026-10-01T00:00:00Z',
  jusqua: '2026-10-02T00:00:00Z',
  pas: 'brut',
};

function messageOf(query: Record<string, unknown>): string {
  try {
    parseSeriesQuery(query);
  } catch (error) {
    expect(error).toBeInstanceOf(BadRequestException);
    return (error as BadRequestException).message;
  }
  throw new Error('la requête aurait dû être refusée');
}

describe('parseSeriesQuery', () => {
  it('lit une requête complète', () => {
    expect(parseSeriesQuery(valid)).toEqual({
      subject: { type: 'animal', id: 'loutre-1' },
      quantity: 'weight',
      step: 'raw',
      from: new Date('2026-10-01T00:00:00Z'),
      to: new Date('2026-10-02T00:00:00Z'),
    });
  });

  it('traduit les trois pas', () => {
    expect(parseSeriesQuery({ ...valid, pas: 'heure' }).step).toBe('hour');
    expect(parseSeriesQuery({ ...valid, pas: 'jour' }).step).toBe('day');
  });

  it('accepte une date seule comme minuit UTC et un décalage horaire', () => {
    const request = parseSeriesQuery({
      ...valid,
      depuis: '2026-10-01',
      jusqua: '2026-10-01T12:00:00+02:00',
    });

    expect(request.from).toEqual(new Date('2026-10-01T00:00:00Z'));
    expect(request.to).toEqual(new Date('2026-10-01T10:00:00Z'));
  });

  it('liste tous les paramètres manquants', () => {
    expect(messageOf({ type: 'animal' })).toBe('paramètres manquants : id');
    expect(messageOf({})).toBe('paramètres manquants : type, id');
    expect(messageOf({ ...valid, grandeur: undefined, pas: '' })).toBe(
      'paramètres manquants : grandeur, pas',
    );
    expect(messageOf({ ...valid, depuis: undefined, jusqua: undefined })).toBe(
      'paramètres manquants : depuis, jusqua',
    );
  });

  it('refuse un type de sujet, une grandeur ou un pas inconnus', () => {
    expect(messageOf({ ...valid, type: 'voiture' })).toContain('type inconnu');
    expect(messageOf({ ...valid, grandeur: 'humidite' })).toContain('grandeur inconnue');
    expect(messageOf({ ...valid, pas: 'semaine' })).toContain('pas inconnu');
    expect(messageOf({ ...valid, pas: 'constructor' })).toContain('pas inconnu');
  });

  it.each(['hier', '2026-13-01', '2026-02-30', '2026-10-01T25:00:00Z', '2026-10-01T10:00:00', '1'])(
    'refuse la date %s',
    (depuis) => {
      expect(messageOf({ ...valid, depuis })).toContain('depuis n\'est pas une date ISO valide');
    },
  );

  it('nomme le paramètre de la date invalide', () => {
    expect(messageOf({ ...valid, jusqua: 'demain' })).toContain('jusqua');
  });

  it('refuse depuis après ou égal à jusqua', () => {
    const message = 'depuis doit être avant jusqua';

    expect(messageOf({ ...valid, depuis: '2026-10-03T00:00:00Z' })).toBe(message);
    expect(messageOf({ ...valid, depuis: valid.jusqua })).toBe(message);
  });

  it('refuse une fenêtre trop grande pour le pas brut mais pas pour les autres', () => {
    const jusqua = new Date(Date.parse(valid.depuis) + MAX_RAW_WINDOW_MS + 1).toISOString();

    expect(messageOf({ ...valid, jusqua })).toContain('fenêtre trop grande pour le pas brut');
    expect(parseSeriesQuery({ ...valid, jusqua, pas: 'heure' }).step).toBe('hour');
    const limite = new Date(Date.parse(valid.depuis) + MAX_RAW_WINDOW_MS).toISOString();
    expect(parseSeriesQuery({ ...valid, jusqua: limite }).step).toBe('raw');
  });

  it('refuse un paramètre répété dans l\'url', () => {
    expect(messageOf({ ...valid, id: ['a', 'b'] })).toBe('id doit être donné une seule fois');
  });

  it('refuse un id démesuré', () => {
    expect(messageOf({ ...valid, id: 'x'.repeat(201) })).toContain('id trop long');
  });
});

describe('parseSubject', () => {
  it('lit le sujet seul', () => {
    expect(parseSubject({ type: 'enclosure', id: 'bassin-loutres' })).toEqual({
      type: 'enclosure',
      id: 'bassin-loutres',
    });
  });

  it('refuse un sujet incomplet ou inconnu', () => {
    expect(() => parseSubject({ type: 'enclosure' })).toThrow('paramètres manquants : id');
    expect(() => parseSubject({ type: 'plante', id: 'x' })).toThrow(BadRequestException);
  });
});
