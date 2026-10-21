import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import type { MonitoringProfile } from '../models/surveillance.models';
import { API_BASE_URL } from '../config/api.config';

@Injectable({ providedIn: 'root' })
export class SurveillanceApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_BASE_URL}/surveillance/profils`;

  getAnimalProfile(animalId: string): Observable<MonitoringProfile> {
    return this.http.get<MonitoringProfile>(`${this.baseUrl}/ANIMAL/${animalId}`);
  }
}