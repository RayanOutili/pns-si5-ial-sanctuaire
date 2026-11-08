import { BadRequestException } from '@nestjs/common';
import type { Quantity } from '../ingestion/measurement';
import type { Subject } from '../registry/sensor-association';

export const MAX_POINTS = 5000;
export const MAX_RAW_WINDOW_MS = 7 * 24 * 3_600_000;
export const MAX_ID_LENGTH = 200;

export type Step = 'raw' | 'hour' | 'day';

// le Record oblige à ajouter ici toute nouvelle grandeur du ms
const QUANTITIES: Record<Quantity, true> = {
  water_temperature: true,
  weight: true,
  door_state: true,
  air_temperature: true,
  air_humidity: true,
  body_temperature: true,
  presence: true,
  latitude: true,
  longitude: true,
};
export const KNOWN_QUANTITIES = Object.keys(QUANTITIES) as Quantity[];

const SUBJECT_TYPES: Subject['type'][] = ['enclosure', 'animal'];
const STEPS: Record<string, Step> = { brut: 'raw', heure: 'hour', jour: 'day' };

export interface SeriesRequest {
  subject: Subject;
  quantity: Quantity;
  step: Step;
  // borne de début incluse et borne de fin exclue
  from: Date;
  to: Date;
}

type RawQuery = Record<string, unknown>;

// date seule (minuit UTC) ou date et heure avec Z ou un décalage
const ISO_DATE =
  /^(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}):(\d{2})(?::(\d{2})(?:\.\d{1,9})?)?(Z|[+-]\d{2}:\d{2}))?$/;

export function parseSeriesQuery(query: RawQuery): SeriesRequest {
  const subject = parseSubject(query);
  const missing = ['grandeur', 'depuis', 'jusqua', 'pas'].filter((name) => isMissing(query[name]));
  if (missing.length > 0) {
    throw new BadRequestException(`paramètres manquants : ${missing.join(', ')}`);
  }

  const quantity = text(query, 'grandeur');
  if (!KNOWN_QUANTITIES.includes(quantity as Quantity)) {
    throw new BadRequestException(
      `grandeur inconnue, valeurs possibles ${KNOWN_QUANTITIES.join(' ')}`,
    );
  }
  const word = text(query, 'pas');
  if (!Object.hasOwn(STEPS, word)) {
    throw new BadRequestException(`pas inconnu, valeurs possibles ${Object.keys(STEPS).join(' ')}`);
  }
  const step = STEPS[word];

  const from = parseDate(query, 'depuis');
  const to = parseDate(query, 'jusqua');
  if (from.getTime() >= to.getTime()) {
    throw new BadRequestException('depuis doit être avant jusqua');
  }
  if (step === 'raw' && to.getTime() - from.getTime() > MAX_RAW_WINDOW_MS) {
    throw new BadRequestException(
      `fenêtre trop grande pour le pas brut, ${MAX_RAW_WINDOW_MS / 86_400_000} jours au plus (choisir le pas heure ou jour)`,
    );
  }
  return { subject, quantity: quantity as Quantity, step, from, to };
}

// le sujet seul sert aussi à la route derniere
export function parseSubject(query: RawQuery): Subject {
  const missing = ['type', 'id'].filter((name) => isMissing(query[name]));
  if (missing.length > 0) {
    throw new BadRequestException(`paramètres manquants : ${missing.join(', ')}`);
  }
  const type = text(query, 'type');
  if (!SUBJECT_TYPES.includes(type as Subject['type'])) {
    throw new BadRequestException(`type inconnu, valeurs possibles ${SUBJECT_TYPES.join(' ')}`);
  }
  const id = text(query, 'id');
  if (id.length > MAX_ID_LENGTH) {
    throw new BadRequestException(`id trop long, ${MAX_ID_LENGTH} caractères au plus`);
  }
  return { type: type as Subject['type'], id };
}

function isMissing(value: unknown): boolean {
  return value === undefined || value === '';
}

// un paramètre répété dans l'url donne un tableau qu'on refuse
function text(query: RawQuery, name: string): string {
  const value = query[name];
  if (typeof value !== 'string') {
    throw new BadRequestException(`${name} doit être donné une seule fois`);
  }
  return value;
}

function parseDate(query: RawQuery, name: string): Date {
  const value = text(query, name);
  const invalid = () =>
    new BadRequestException(
      `${name} n'est pas une date ISO valide, exemples 2026-10-01 ou 2026-10-01T08:30:00Z`,
    );
  const match = ISO_DATE.exec(value);
  if (!match) throw invalid();

  // le constructeur Date accepte le 30 février et le recale donc on revérifie les composantes
  const [year, month, day] = [Number(match[1]), Number(match[2]), Number(match[3])];
  const calendar = new Date(Date.UTC(year, month - 1, day));
  if (
    calendar.getUTCFullYear() !== year ||
    calendar.getUTCMonth() !== month - 1 ||
    calendar.getUTCDate() !== day
  ) {
    throw invalid();
  }
  if (match[4] !== undefined && (Number(match[4]) > 23 || Number(match[5]) > 59)) throw invalid();
  if (match[6] !== undefined && Number(match[6]) > 59) throw invalid();

  const date = new Date(match[4] === undefined ? `${value}T00:00:00Z` : value);
  if (Number.isNaN(date.getTime())) throw invalid();
  return date;
}
