export type TrendItem = { month: string; value: number };
export type Enclosure = { code: string; name: string; count: string; animals: string; keeper: string; tone: string };
export type DirectionAlert = { title: string; detail: string; owner: string; tone: string; icon: string };

export const occupancy: TrendItem[] = [
  { month: 'Mai', value: 42 }, { month: 'Juin', value: 44 }, { month: 'Juil.', value: 46 },
  { month: 'Août', value: 47 }, { month: 'Sept.', value: 48 }, { month: 'Oct.', value: 48 },
];

export const enclosures: Enclosure[] = [
  { code: 'B03', name: 'Bambouseraie', count: '3/6', animals: '3 animaux', keeper: 'Camille Laurent', tone: 'warning' },
  { code: 'A01', name: 'Clairière tortues', count: '4/6', animals: '4 animaux', keeper: 'Camille Laurent', tone: 'success' },
  { code: 'V02', name: 'Volière aras', count: '4/6', animals: '4 animaux', keeper: 'Camille Laurent', tone: 'warning' },
  { code: 'B01', name: 'Bambouseraie', count: '4/5', animals: '4 animaux', keeper: 'Léa Bernard', tone: 'success' },
  { code: 'A02', name: 'Clairière tortues', count: '4/5', animals: '4 animaux', keeper: 'Léa Bernard', tone: 'success' },
  { code: 'V01', name: 'Volière aras', count: '4/5', animals: '4 animaux', keeper: 'Samir Petit', tone: 'success' },
];

export const alerts: DirectionAlert[] = [
  { title: 'Nala · Température élevée', detail: 'B03 · 39,2 °C, seuil > 39,0 °C', owner: 'Dr Inès Moreau · Contrôle à 10:00', tone: 'danger', icon: 'heartPulse' },
  { title: 'B03 · Humidité trop élevée', detail: '82 % pour une cible de 55–75 %', owner: 'Camille Laurent · Aération à 10:15', tone: 'warning', icon: 'triangleAlert' },
  { title: 'V02 · Grillage endommagé', detail: 'Panneau est · zone sécurisée', owner: 'Camille Laurent · Entretien à 10:30', tone: 'warning', icon: 'triangleAlert' },
];