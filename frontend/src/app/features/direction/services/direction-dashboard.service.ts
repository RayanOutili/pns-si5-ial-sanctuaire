import { Injectable, inject } from '@angular/core';
import { catchError, forkJoin, map, Observable, of } from 'rxjs';
import { MonitoringApiService } from '../../../core/services/monitoring-api.service';
import { RegistryApiService } from '../../../core/services/registry-api.service';
import { SensorApiService } from '../../../core/services/sensor-api.service';
import type { AlertView } from '../../../core/models/monitoring.models';
import type { EnclosureView } from '../../../core/models/registry.models';
import type { DirectionDashboard } from '../models/direction.models';
import { occupancy } from '../mocks/direction.mock';

@Injectable({ providedIn: 'root' })
export class DirectionDashboardService {
  private readonly registryApi = inject(RegistryApiService);
  private readonly monitoringApi = inject(MonitoringApiService);
  private readonly sensorApi = inject(SensorApiService);

  load(): Observable<DirectionDashboard> {
    return forkJoin({
      enclosures: this.registryApi.listEnclosures().pipe(catchError(() => of([] as EnclosureView[]))),
      alerts: this.monitoringApi.listActiveAlerts().pipe(catchError(() => of([] as AlertView[]))),
      sensors: this.sensorApi.listSensors().pipe(catchError(() => of([]))),
    }).pipe(
      map(({ enclosures, alerts, sensors }) => {
        const animalCount = enclosures.reduce((total, enclosure) => total + enclosure.animals.length, 0);
        const capacity = enclosures.reduce((total, enclosure) => total + enclosure.capacity, 0);
        return {
          enclosures: enclosures.map((enclosure) => ({
            code: enclosure.id,
            name: enclosure.name,
            count: `${enclosure.animals.length}/${enclosure.capacity}`,
            animals: `${enclosure.animals.length} anim${enclosure.animals.length > 1 ? 'aux' : 'al'}`,
            keeper: enclosure.keepers.join(', ') || 'Aucun soigneur affecté',
            tone: enclosure.animals.length >= enclosure.capacity ? 'warning' : 'success',
          })),
          alerts,
          sensors,
          occupancy,
          animalCount,
          capacity,
        };
      }),
    );
  }
}