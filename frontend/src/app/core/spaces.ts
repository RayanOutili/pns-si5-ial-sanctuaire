export type SpaceId = 'soigneur' | 'veterinaire' | 'direction';

export type Space = {
  id: SpaceId;
  label: string;
  path: string;
  links: { label: string; path: string }[];
  // identité de démonstration tant que l'authentification n'est pas branchée
  user: { id: string; name: string };
};

export const SPACES: Record<SpaceId, Space> = {
  soigneur: {
    id: 'soigneur',
    label: 'Espace soigneur',
    path: '/soigneur',
    links: [{ label: 'Ma journée', path: '/soigneur' }],
    user: { id: 'camille', name: 'Camille' },
  },
  veterinaire: {
    id: 'veterinaire',
    label: 'Espace vétérinaire',
    path: '/veterinaire',
    links: [{ label: 'Dossiers', path: '/veterinaire' }],
    user: { id: 'lea', name: 'Léa' },
  },
  direction: {
    id: 'direction',
    label: 'Espace direction',
    path: '/direction',
    links: [{ label: 'Le refuge', path: '/direction' }],
    user: { id: 'direction', name: 'Direction' },
  },
};
