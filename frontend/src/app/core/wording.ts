import type { Alert, Animal, Enclosure, Sensor } from './api/models';

/** les mots affichés à l'écran pour ce que le backend renvoie en codes */

export type Tone = 'critique' | 'attention' | 'en-cours' | 'normal' | 'muet';
export type IconName =
  | 'thermometre' | 'balance' | 'porte' | 'muet' | 'alerte' | 'capteur' | 'chevron' | 'bas'
  | 'dossier' | 'stethoscope' | 'repas' | 'patte' | 'valider' | 'equipe' | 'goutte' | 'position';

const QUANTITIES: Record<string, { label: string; icon: IconName; unit: string }> = {
  water_temperature: { label: 'Température de l\'eau', icon: 'thermometre', unit: '°C' },
  weight: { label: 'Poids', icon: 'balance', unit: 'kg' },
  door_state: { label: 'Porte', icon: 'porte', unit: '' },
  air_temperature: { label: 'Température de l\'air', icon: 'thermometre', unit: '°C' },
  air_humidity: { label: 'Humidité de l\'air', icon: 'goutte', unit: '%' },
  body_temperature: { label: 'Température corporelle', icon: 'thermometre', unit: '°C' },
  presence: { label: 'Présence', icon: 'patte', unit: '' },
  // la latitude et la longitude sont deux canaux du même collier
  latitude: { label: 'Position GPS', icon: 'position', unit: '°' },
  longitude: { label: 'Position GPS', icon: 'position', unit: '°' },
};

const ENCLOSURE_TYPES: Record<string, string> = {
  aquatic: 'Aquatique',
  terrestrial: 'Terrestre',
  aviary: 'Volière',
};

export function quantityLabel(quantity: string): string {
  return QUANTITIES[quantity]?.label ?? quantity;
}

export function quantityIcon(quantity: string): IconName {
  return QUANTITIES[quantity]?.icon ?? 'capteur';
}

export function quantityUnit(quantity: string): string {
  return QUANTITIES[quantity]?.unit ?? '';
}

export function enclosureType(type: string): string {
  return ENCLOSURE_TYPES[type] ?? type;
}

export function plural(count: number, one: string, many: string): string {
  if (count === 0) return `aucun ${one}`;
  return `${count} ${count > 1 ? many : one}`;
}

// les identifiants des personnes servent de prénom en attendant les comptes
export function personName(id: string | null): string {
  if (!id) return 'quelqu\'un';
  return id.charAt(0).toUpperCase() + id.slice(1);
}

export function clock(iso: string): string {
  return new Date(iso).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
}

export function formatMeasurementTime(iso: string): string {
  const d = new Date(iso);
  const now = new Date();
  const isToday =
    d.getFullYear() === now.getFullYear() &&
    d.getMonth() === now.getMonth() &&
    d.getDate() === now.getDate();
  const time = d.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
  if (isToday) {
    return `à ${time}`;
  }
  const dateStr = d.toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' });
  return `le ${dateStr} à ${time}`;
}

export function ago(iso: string, now = new Date()): string {
  const minutes = Math.max(0, Math.round((now.getTime() - new Date(iso).getTime()) / 60000));
  if (minutes < 1) return 'à l\'instant';
  if (minutes < 60) return `${minutes} min`;
  const hours = Math.round(minutes / 60);
  if (hours < 24) return `${hours} h`;
  return plural(Math.round(hours / 24), 'jour', 'jours');
}

export function longDate(date = new Date()): string {
  const text = date.toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' });
  return text.charAt(0).toUpperCase() + text.slice(1);
}

export function alertTone(alert: Alert): Tone {
  if (alert.status === 'ACKNOWLEDGED') return 'en-cours';
  if (alert.kind === 'SENSOR_SILENT' || alert.kind === 'TELEMETRY_SILENT') return 'muet';
  if (alert.kind === 'ON_SITE_CHECK') return 'attention';
  return 'critique';
}

export function toneLabel(tone: Tone): string {
  return { critique: 'Urgent', attention: 'À vérifier', 'en-cours': 'Pris en charge', normal: 'Tout va bien', muet: 'Muet' }[tone];
}

export function alertIcon(alert: Alert): IconName {
  if (alert.kind === 'SENSOR_SILENT' || alert.kind === 'TELEMETRY_SILENT') return 'muet';
  return quantityIcon(alert.quantity);
}

export function alertTitle(alert: Alert): string {
  switch (alert.kind) {
    case 'SENSOR_SILENT':
      return `Le capteur ${alert.subject.id} ne donne plus de nouvelles`;
    case 'TELEMETRY_SILENT':
      return 'La télémétrie ne répond plus';
    case 'ON_SITE_CHECK':
      return `${quantityLabel(alert.quantity)} impossible, à vérifier sur place`;
    default:
      if (alert.quantity === 'door_state') return 'La porte est restée ouverte trop longtemps';
      return `${quantityLabel(alert.quantity)} hors de la normale`;
  }
}

export function alertSentence(alert: Alert, names: Names): string {
  // la raison brute d'une porte parle de valeurs 0 et 1 donc on la réécrit
  const duration = alert.reason.match(/depuis plus de (.+)$/);
  if (alert.quantity === 'door_state' && alert.kind === 'OUT_OF_NORMAL_RANGE') {
    return `${names.subject(alert.subject.type, alert.subject.id)}. La porte est ouverte${duration ? ` depuis plus de ${duration[1]}` : ''}.`;
  }
  const reason = alert.reason.charAt(0).toUpperCase() + alert.reason.slice(1);
  return `${names.subject(alert.subject.type, alert.subject.id)}. ${reason}.`.replace('..', '.');
}

export function alertFollowUp(alert: Alert): string {
  if (alert.status === 'ACKNOWLEDGED' && alert.acknowledgedAt) {
    return `Pris en charge par ${personName(alert.acknowledgedBy)} à ${clock(alert.acknowledgedAt)}`;
  }
  return `Depuis ${clock(alert.raisedAt)}, personne ne s'en occupe encore`;
}

/** retrouve le nom lisible d'un sujet d'alerte à partir du registre */
export class Names {
  constructor(
    private readonly enclosures: Enclosure[],
    private readonly animals: Animal[],
    private readonly sensors: Sensor[],
  ) {}

  subject(type: string, id: string): string {
    if (type === 'enclosure') return this.enclosures.find((e) => e.id === id)?.name ?? id;
    if (type === 'animal') return this.animals.find((a) => a.id === id)?.name ?? id;
    if (type === 'service') return 'Service de télémétrie';
    if (type === 'sensor') {
      const sensor = this.sensors.find((s) => s.deviceId === id);
      return sensor ? `${this.subject(sensor.subject.type, sensor.subject.id)}, capteur ${id}` : `Capteur ${id}`;
    }
    return id;
  }

  // l'enclos où se passe une alerte pour la ranger au bon endroit
  enclosureOf(type: string, id: string): string | null {
    if (type === 'enclosure') return id;
    if (type === 'animal') return this.animals.find((a) => a.id === id)?.enclosureId ?? null;
    if (type === 'sensor') {
      const sensor = this.sensors.find((s) => s.deviceId === id);
      return sensor ? this.enclosureOf(sensor.subject.type, sensor.subject.id) : null;
    }
    return null;
  }
}

const ORDER: Tone[] = ['critique', 'muet', 'attention', 'en-cours', 'normal'];

// le statut le plus grave d'un groupe d'alertes
export function worstTone(alerts: Alert[]): Tone {
  const tones = alerts.map(alertTone);
  return ORDER.find((tone) => tones.includes(tone)) ?? 'normal';
}

export type OwlState = 'veille' | 'alerte' | 'endormie';
export type TelemetryState = { dernierBattement: string | null; silencieuse: boolean };

// la chouette s'endort si la télémétrie se tait et s'inquiète si une alerte attend quelqu'un
export function owlState(alerts: Alert[], telemetry: TelemetryState | null = null): OwlState {
  if (telemetry?.silencieuse || alerts.some((a) => a.kind === 'TELEMETRY_SILENT')) return 'endormie';
  if (alerts.some((a) => a.status === 'OPEN')) return 'alerte';
  return 'veille';
}

export function owlMessage(alerts: Alert[], telemetry: TelemetryState | null = null): { title: string; text: string } {
  const state = owlState(alerts, telemetry);
  if (state === 'endormie') return { title: 'Hulotte s\'est endormie', text: 'La télémétrie ne donne plus signe de vie.' };
  const open = alerts.filter((a) => a.status === 'OPEN').length;
  if (state === 'alerte') {
    return { title: 'Hulotte s\'inquiète', text: `${plural(open, 'alerte attend', 'alertes attendent')} que quelqu'un s'en occupe.` };
  }
  if (telemetry?.dernierBattement) {
    return { title: 'Hulotte veille', text: `La télémétrie a donné signe de vie ${since(telemetry.dernierBattement)}.` };
  }
  return { title: 'Hulotte veille', text: 'Tout ce qui est ouvert est pris en charge.' };
}

export function since(iso: string, now = new Date()): string {
  const seconds = Math.max(0, Math.round((now.getTime() - new Date(iso).getTime()) / 1000));
  if (seconds < 5) return 'à l\'instant';
  if (seconds < 60) return `il y a ${seconds} secondes`;
  return `il y a ${ago(iso, now)}`;
}
