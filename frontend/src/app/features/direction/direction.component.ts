import { Component } from '@angular/core';
import { IconComponent } from '../../shared/ui/icon/icon.component';
import { LayoutComponent } from '../../core/layout/main-layout/layout.component';
import { getRole } from '../../core/mocks/roles.mock';
import { alerts, enclosures, occupancy } from './mocks/direction.mock';
import { DirectionAlertsComponent } from './components/direction-alerts/direction-alerts.component';
import { DirectionEnclosuresComponent } from './components/direction-enclosures/direction-enclosures.component';
import { DirectionManagementComponent } from './components/direction-management/direction-management.component';
import { DirectionTrendsComponent } from './components/direction-trends/direction-trends.component';

@Component({
  selector: 'app-direction',
  standalone: true,
  imports: [LayoutComponent, IconComponent, DirectionTrendsComponent, DirectionEnclosuresComponent, DirectionAlertsComponent, DirectionManagementComponent],
  templateUrl: './direction.component.html',
  styleUrl: './direction.component.css',
})
export class DirectionComponent {
  readonly role = getRole('direction');
  readonly occupancy = occupancy;
  readonly enclosures = enclosures;
  readonly alerts = alerts;
}
