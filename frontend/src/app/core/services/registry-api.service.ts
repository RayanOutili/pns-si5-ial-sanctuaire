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
}