import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import type { AlertView } from '../models/monitoring.models';
import { API_BASE_URL } from '../config/api.config';

@Injectable({ providedIn: 'root' })
export class MonitoringApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_BASE_URL}/alertes`;

  listActiveAlerts(): Observable<AlertView[]> {
    return this.http.get<AlertView[]>(this.baseUrl, { params: { statut: 'ACTIVE' } });
  }
}