export type AnimalSex = 'FEMALE' | 'MALE' | 'UNKNOWN';

export type EnclosureView = {
  id: string;
  name: string;
  type: string;
  capacity: number;
  animals: string[];
  keepers: string[];
};

export type AnimalView = {
  id: string;
  name: string;
  species: string;
  sex: AnimalSex;
  birthDate: string | null;
  arrivalDate: string;
  enclosureId: string | null;
  history: StayView[];
};

export type StayView = {
  enclosureId: string;
  since: string;
  until: string | null;
};