import { Component } from '@angular/core';
import { IconComponent } from '../../shared/ui/icon/icon.component';
import { LayoutComponent } from '../../core/layout/main-layout/layout.component';
import { getRole } from '../../core/mocks/roles.mock';
import { habitats, tasks } from './mocks/soigneur.mock';
import { SoigneurFieldWorkComponent } from './components/soigneur-field-work/soigneur-field-work.component';
import { SoigneurHabitatsComponent } from './components/soigneur-habtitats/soigneur-habitats.component';
import { SoigneurObservationComponent } from './components/soigneur-observation/soigneur-observation.component';
import { SoigneurSummaryComponent } from './components/soigneur-summary/soigneur-summary.component';

@Component({ selector: 'app-soigneur', standalone: true, imports: [LayoutComponent, IconComponent, SoigneurSummaryComponent, SoigneurHabitatsComponent, SoigneurObservationComponent, SoigneurFieldWorkComponent], templateUrl: './soigneur.component.html', styleUrl: './soigneur.component.css' })
export class SoigneurComponent {
  readonly role = getRole('soigneur');
  readonly habitats = habitats;
  readonly tasks = tasks;
}
