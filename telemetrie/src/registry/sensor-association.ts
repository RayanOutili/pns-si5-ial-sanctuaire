import { Quantity } from '../ingestion/measurement';

// Sujet d'une mesure : l'animal ou l'enclos concerné
export interface Subject {
  type: 'enclosure' | 'animal';
  id: string;
}

// Message publié par le Registre du backend (contrats/association-capteur.schema.json)
export interface SensorAssociation {
  deviceId: string;
  quantity: Quantity;
  subject: Subject;
}
