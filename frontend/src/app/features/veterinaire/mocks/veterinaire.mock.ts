export const steps = ['✓ Accueil', '02 · Soins en cours', '03 · Récupération', '04 · Semi-liberté'];

export type MedicalHistoryEntry = {
  date: string;
  title: string;
  text: string;
  author: string;
};

export const history: MedicalHistoryEntry[] = [
  { date: '14 OCT. · 09:25', title: 'Contrôle de température demandé', text: '39,2 °C, appétit réduit. Observation respiratoire par le soigneur avant consultation.', author: 'Dr Inès Moreau · Suivi en cours' },
  { date: '12 OCT. · 14:30', title: 'Amélioration de la respiration', text: 'Auscultation plus claire, poids stable à 4,8 kg. Maintien du protocole de soins.', author: 'Dr Inès Moreau · Consultation' },
  { date: '10 OCT. · 11:00', title: 'Diagnostic : infection respiratoire', text: 'Mise en place du traitement et surveillance quotidienne de la température et de l’appétit.', author: 'Dr Inès Moreau · Diagnostic initial' },
  { date: '05 OCT. · 09:00', title: 'Baisse de la prise alimentaire', text: 'Ration consommée à 70 %. Renforcement des observations et contrôle respiratoire programmé.', author: 'Camille Laurent · Observation transmise' },
];

export const tabs = ['Synthèse clinique', 'Historique médical · 6', 'Traitements · 1', 'Documents · 4', 'Saisie · Consultation / traitement'];