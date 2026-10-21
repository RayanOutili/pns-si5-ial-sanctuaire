import { Injectable, inject } from '@angular/core';
import { catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { MonitoringApiService } from '../../../core/services/monitoring-api.service';
import { RegistryApiService } from '../../../core/services/registry-api.service';
import { SurveillanceApiService } from '../../../core/services/surveillance-api.service';
import type { VeterinaireDashboard } from '../models/veterinaire.models';
import { history } from '../mocks/veterinaire.mock';

@Injectable({ providedIn: 'root' })
export class VeterinaireDashboardService {
  private readonly registryApi = inject(RegistryApiService);
  private readonly monitoringApi = inject(MonitoringApiService);
  private readonly surveillanceApi = inject(SurveillanceApiService);

  load(animalId?: string) {
    return this.registryApi.listAnimals().pipe(
      map((animals) => animalId ? animals.find((animal) => animal.id === animalId) ?? null : animals[0] ?? null),
      switchMap((animal) => animal ? this.loadAnimalDashboard(animal.id) : of(null)),
      catchError(() => of(null)),
    );
  }

  private loadAnimalDashboard(animalId: string) {
    return forkJoin({
      animal: this.registryApi.getAnimal(animalId),
      enclosures: this.registryApi.listEnclosures(),
      alerts: this.monitoringApi.listActiveAlerts(),
      profile: this.surveillanceApi.getAnimalProfile(animalId).pipe(catchError(() => of(null))),
    }).pipe(
      map(({ animal, enclosures, alerts, profile }) => ({
        animal,
        enclosure: enclosures.find((enclosure) => enclosure.id === animal.enclosureId) ?? null,
        alerts: alerts.filter((alert) => alert.subject.type === 'ANIMAL' && alert.subject.id === animal.id),
        profile,
        history,
      })),
      catchError(() => of(null)),
    );
  }
}