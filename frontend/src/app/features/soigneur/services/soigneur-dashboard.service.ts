import { Injectable, inject } from '@angular/core';
import { forkJoin, map, catchError, of, Observable } from 'rxjs';
import { RegistryApiService } from '../../../core/services/registry-api.service';
import { MonitoringApiService } from '../../../core/services/monitoring-api.service';
import type { AnimalView, EnclosureView } from '../../../core/models/registry.models';
import type { AlertView } from '../../../core/models/monitoring.models';
import type { FieldTask, HabitatView, SoigneurDashboard } from '../models/soigneur.models';
import { SoigneurWorkPlanService } from './soigneur-work-plan.service';
import { habitats } from '../mocks/soigneur.mock';

@Injectable({ providedIn: 'root' })
export class SoigneurDashboardService {
  private readonly registryApi = inject(RegistryApiService);
  private readonly monitoringApi = inject(MonitoringApiService);
  private readonly workPlan = inject(SoigneurWorkPlanService);

  load(): Observable<SoigneurDashboard> {
    return forkJoin({
      enclosures: this.registryApi.listEnclosures(),
      animals: this.registryApi.listAnimals(),
      alerts: this.monitoringApi.listActiveAlerts(),
      tasks: this.workPlan.loadTasks(),
    }).pipe(
      map(({ enclosures, animals, alerts, tasks }) => ({
        enclosures,
        animals,
        habitats: enclosures.map((enclosure) => this.toHabitat(enclosure, animals, alerts)),
        alerts,
        tasks,
        summary: this.toSummary(enclosures, animals, alerts, tasks),
      })),
      catchError(() => of(this.emptyDashboard())),
    );
  }

  private toHabitat(enclosure: EnclosureView, animals: AnimalView[], alerts: AlertView[]): HabitatView {
    const occupants = animals.filter((animal) => animal.enclosureId === enclosure.id);
    const names = occupants.map((animal) => animal.name).join(', ');
    const enclosureAlerts = alerts.filter((alert) => alert.subject.type === 'ENCLOSURE' && alert.subject.id === enclosure.id);
    const animalAlerts = alerts.filter((alert) => occupants.some((animal) => alert.subject.type === 'ANIMAL' && alert.subject.id === animal.id));
    const hasAlerts = enclosureAlerts.length > 0 || animalAlerts.length > 0;


    // TODO: Consider implementing 'next' field based on tasks related to this habitat, or remove it if not applicable.
    return {
      code: enclosure.id,
      name: enclosure.name,
      status: hasAlerts ? 'Intervention attendue' : 'Suivi normal',
      image: '',
      summary: `${occupants.length} animal${occupants.length > 1 ? 'x' : ''}${names ? ` · ${names}` : ''}`,
      health: animalAlerts.length > 0
        ? { label: `${animalAlerts.length} alerte${animalAlerts.length > 1 ? 's' : ''} animale${animalAlerts.length > 1 ? 's' : ''}`, tone: 'danger' }
        : { label: `${occupants.length} animaux recensés`, tone: 'success' },
      condition: enclosureAlerts.length > 0
        ? { label: `${enclosureAlerts.length} alerte${enclosureAlerts.length > 1 ? 's' : ''} de condition`, tone: 'warning' }
        : { label: 'Aucune alerte de condition', tone: 'success' },
      next: 'Aucune tâche planifiée',
    };
  }

  private toSummary(enclosures: EnclosureView[], animals: AnimalView[], alerts: AlertView[], tasks: FieldTask[]) {
    const activeSubjects = new Set(alerts.map((alert) => `${alert.subject.type}:${alert.subject.id}`));
    const activeHabitatIds = new Set(
      alerts.filter((alert) => alert.subject.type === 'ENCLOSURE').map((alert) => alert.subject.id),
    );
    const completedTaskCount = tasks.filter((task) => task.completed).length;

    return {
      habitatCount: enclosures.length,
      animalCount: animals.filter((animal) => enclosures.some((enclosure) => enclosure.id === animal.enclosureId)).length,
      monitoredAnimalCount: animals.filter((animal) => activeSubjects.has(`ANIMAL:${animal.id}`)).length,
      completedTaskCount,
      taskCount: tasks.length,
      activeHabitatCount: activeHabitatIds.size,
      activeAlertCount: alerts.length,
      outOfNormalRangeAlertCount: alerts.filter((alert) => alert.kind === 'OUT_OF_NORMAL_RANGE').length,
      onSiteCheckAlertCount: alerts.filter((alert) => alert.kind === 'ON_SITE_CHECK').length,
    };
  }

  private emptyDashboard(): SoigneurDashboard {
    return {
      enclosures: [],
      animals: [],
      habitats: [],
      tasks: [],
      alerts: [],
      summary: {
        habitatCount: 0,
        animalCount: 0,
        monitoredAnimalCount: 0,
        completedTaskCount: 0,
        taskCount: 0,
        activeHabitatCount: 0,
        activeAlertCount: 0,
        outOfNormalRangeAlertCount: 0,
        onSiteCheckAlertCount: 0,
      },
    };
  }
}