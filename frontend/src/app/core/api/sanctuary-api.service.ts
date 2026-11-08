import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import type {
  Alert,
  Animal,
  Eaten,
  Enclosure,
  LatestMeasurement,
  Meal,
  MedicalRecord,
  MonitoringProfile,
  NormalRange,
  Observation,
  Sensor,
  SeriesPoint,
} from './models';
import type { TelemetryState } from '../wording';

const API = '/api';

/** un seul point d'entrée vers le backend avec une méthode par route */
@Injectable({ providedIn: 'root' })
export class SanctuaryApi {
  private readonly http = inject(HttpClient);

  // registre
  enclosures(): Observable<Enclosure[]> {
    return this.http.get<Enclosure[]>(`${API}/registre/enclos`);
  }

  animals(): Observable<Animal[]> {
    return this.http.get<Animal[]>(`${API}/registre/animaux`);
  }

  animal(animalId: string): Observable<Animal> {
    return this.http.get<Animal>(`${API}/registre/animaux/${animalId}`);
  }

  sensors(): Observable<Sensor[]> {
    return this.http.get<Sensor[]>(`${API}/registre/capteurs`);
  }

  // surveillance
  activeAlerts(enclosureId?: string): Observable<Alert[]> {
    const params: Record<string, string> = { statut: 'ACTIVE' };
    if (enclosureId) params['enclos'] = enclosureId;
    return this.http.get<Alert[]>(`${API}/alertes`, { params });
  }

  acknowledge(alertId: string, by: string): Observable<Alert> {
    return this.http.post<Alert>(`${API}/alertes/${alertId}/prise-en-charge`, { by });
  }

  resolve(alertId: string, by: string): Observable<Alert> {
    return this.http.post<Alert>(`${API}/alertes/${alertId}/resolution`, { by });
  }

  telemetryState(): Observable<TelemetryState> {
    return this.http.get<TelemetryState>(`${API}/surveillance/telemetrie`);
  }

  profile(type: string, id: string): Observable<MonitoringProfile> {
    return this.http.get<MonitoringProfile>(`${API}/surveillance/profils/${type}/${id}`);
  }

  defineRange(type: string, id: string, quantity: string, range: NormalRange): Observable<MonitoringProfile> {
    return this.http.put<MonitoringProfile>(`${API}/surveillance/profils/${type}/${id}/plages/${quantity}`, range);
  }

  // soins quotidiens
  observations(enclosureId: string): Observable<Observation[]> {
    return this.http.get<Observation[]>(`${API}/soins/observations`, { params: { enclos: enclosureId } });
  }

  meals(enclosureId: string): Observable<Meal[]> {
    return this.http.get<Meal[]>(`${API}/soins/repas`, { params: { enclos: enclosureId } });
  }

  addObservation(animalId: string, author: string, text: string, flagged: boolean): Observable<Observation> {
    return this.http.post<Observation>(`${API}/soins/observations`, {
      animalId,
      author,
      text,
      observedAt: new Date().toISOString(),
      flagged,
    });
  }

  addMeal(animalId: string, author: string, food: string, quantityGrams: number, eaten: Eaten): Observable<Meal> {
    return this.http.post<Meal>(`${API}/soins/repas`, {
      animalId,
      author,
      mealAt: new Date().toISOString(),
      food,
      quantityGrams,
      eaten,
    });
  }

  // dossier médical
  medicalRecord(animalId: string): Observable<MedicalRecord> {
    return this.http.get<MedicalRecord>(`${API}/dossier-medical/animaux/${animalId}`);
  }

  addConsultation(animalId: string, veterinarian: string, diagnosis: string, notes: string): Observable<unknown> {
    return this.http.post(`${API}/dossier-medical/animaux/${animalId}/consultations`, {
      veterinarian,
      diagnosis,
      notes,
      consultedAt: new Date().toISOString(),
    });
  }

  addTreatment(animalId: string, prescribedBy: string, name: string, dosage: string, plannedEndDate: string): Observable<unknown> {
    return this.http.post(`${API}/dossier-medical/animaux/${animalId}/traitements`, {
      prescribedBy,
      name,
      dosage,
      consultationId: null,
      startDate: today(),
      plannedEndDate,
    });
  }

  closeTreatment(animalId: string, treatmentId: string, by: string): Observable<unknown> {
    return this.http.post(`${API}/dossier-medical/animaux/${animalId}/traitements/${treatmentId}/cloture`, {
      by,
      endDate: today(),
    });
  }

  // séries de mesures relayées par le backend depuis la télémétrie
  series(type: string, id: string, quantity: string, days: number, step: 'jour' | 'heure' = 'jour'): Observable<SeriesPoint[]> {
    const until = new Date();
    const since = new Date(until.getTime() - days * 24 * 3600 * 1000);
    return this.http.get<SeriesPoint[]>(`${API}/series`, {
      params: { type, id, grandeur: quantity, depuis: since.toISOString(), jusqua: until.toISOString(), pas: step },
    });
  }

  latest(type: string, id: string): Observable<LatestMeasurement[]> {
    return this.http.get<LatestMeasurement[]>(`${API}/series/derniere`, { params: { type, id } });
  }
}

function today(): string {
  return new Date().toISOString().slice(0, 10);
}
