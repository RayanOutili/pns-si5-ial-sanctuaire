export interface SeriesPoint {
  date: string;
  moyenne: number;
  minimum: number;
  maximum: number;
  nombre: number;
  unite: string;
}

export interface LatestMeasurement {
  grandeur: string;
  valeur: number;
  unite: string;
  date: string;
  capteur: string;
}
