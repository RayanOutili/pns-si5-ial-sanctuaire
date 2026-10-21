import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import type { SensorView } from '../models/sensor.models';
import { API_BASE_URL } from '../config/api.config';

@Injectable({ providedIn: 'root' })
export class SensorApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_BASE_URL}/registre/capteurs`;

  listSensors(): Observable<SensorView[]> {
    return this.http.get<SensorView[]>(this.baseUrl);
  }
}