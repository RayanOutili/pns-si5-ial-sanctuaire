import { Component, OnInit, inject } from '@angular/core';
import { IconComponent } from '../../shared/ui/icon/icon.component';
import { LayoutComponent } from '../../core/layout/main-layout/layout.component';
import { getRole } from '../../core/mocks/roles.mock';
import type { AlertView } from '../../core/models/monitoring.models';
import type { AnimalView, EnclosureView } from '../../core/models/registry.models';
import type { HabitatView, FieldTask, SoigneurSummary } from './models/soigneur.models';
import { SoigneurDashboardService } from './services/soigneur-dashboard.service';
import { SoigneurFieldWorkComponent } from './components/soigneur-field-work/soigneur-field-work.component';
import { SoigneurHabitatsComponent } from './components/soigneur-habtitats/soigneur-habitats.component';
import { SoigneurObservationComponent } from './components/soigneur-observation/soigneur-observation.component';
import { SoigneurSummaryComponent } from './components/soigneur-summary/soigneur-summary.component';

@Component({ selector: 'app-soigneur', standalone: true, imports: [LayoutComponent, IconComponent, SoigneurSummaryComponent, SoigneurHabitatsComponent, SoigneurObservationComponent, SoigneurFieldWorkComponent], templateUrl: './soigneur.component.html', styleUrl: './soigneur.component.css' })
export class SoigneurComponent implements OnInit {
  readonly role = getRole('soigneur');
  private readonly dashboardService = inject(SoigneurDashboardService);
  habitats: HabitatView[] = [];
  tasks: FieldTask[] = [];
  alerts: AlertView[] = [];
  enclosures: EnclosureView[] = [];
  animals: AnimalView[] = [];
  summary: SoigneurSummary = {
    habitatCount: 0, animalCount: 0, monitoredAnimalCount: 0,
    completedTaskCount: 0, taskCount: 0, activeHabitatCount: 0, activeAlertCount: 0,
    outOfNormalRangeAlertCount: 0, onSiteCheckAlertCount: 0,
  };

  ngOnInit(): void {
    this.dashboardService.load().subscribe((dashboard) => {
      this.habitats = dashboard.habitats;
      this.tasks = dashboard.tasks;
      this.alerts = dashboard.alerts;
      this.enclosures = dashboard.enclosures;
      this.animals = dashboard.animals;
      this.summary = dashboard.summary;
    });
  }
}
