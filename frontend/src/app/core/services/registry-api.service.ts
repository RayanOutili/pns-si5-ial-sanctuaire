import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import type { AnimalView, EnclosureView } from '../models/registry.models';
import { API_BASE_URL } from '../config/api.config';

@Injectable({ providedIn: 'root' })
export class RegistryApiService {
  private readonly http = inject(HttpClient);

  private readonly baseUrl = `${API_BASE_URL}/registre`;

  listEnclosures(): Observable<EnclosureView[]> {
    return this.http.get<EnclosureView[]>(`${this.baseUrl}/enclos`);
  }

  listAnimals(): Observable<AnimalView[]> {
    return this.http.get<AnimalView[]>(`${this.baseUrl}/animaux`);
  }

  getAnimal(animalId: string): Observable<AnimalView> {
    return this.http.get<AnimalView>(`${this.baseUrl}/animaux/${animalId}`);
  }

  createAnimal(request: NewAnimalRequest): Observable<AnimalView> {
    return this.http.post<AnimalView>(`${this.baseUrl}/animaux`, request);
  }

  createEnclosure(request: NewEnclosureRequest): Observable<EnclosureView> {
    return this.http.post<EnclosureView>(`${this.baseUrl}/enclos`, request);
  }
}

export type NewAnimalRequest = {
  id: string;
  name: string;
  species: string;
  sex: 'FEMALE' | 'MALE' | 'UNKNOWN';
  birthDate: string | null;
  arrivalDate: string;
  enclosureId: string;
};

export type NewEnclosureRequest = {
  id: string;
  name: string;
  type: 'terrestrial' | 'aquatic' | 'aviary';
  capacity: number;
};