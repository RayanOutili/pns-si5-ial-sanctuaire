import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { IconComponent } from '../../shared/ui/icon/icon.component';
import { LayoutComponent } from '../../core/layout/main-layout/layout.component';
import { getRole } from '../../core/mocks/roles.mock';
import type { AlertView } from '../../core/models/monitoring.models';
import type { DirectionEnclosure } from './models/direction.models';
import type { TrendItem } from './mocks/direction.mock';
import { DirectionDashboardService } from './services/direction-dashboard.service';
import { DirectionAlertsComponent } from './components/direction-alerts/direction-alerts.component';
import { DirectionEnclosuresComponent } from './components/direction-enclosures/direction-enclosures.component';
import { DirectionManagementComponent } from './components/direction-management/direction-management.component';
import { DirectionTrendsComponent } from './components/direction-trends/direction-trends.component';

@Component({
  selector: 'app-direction',
  standalone: true,
  imports: [DecimalPipe, LayoutComponent, IconComponent, DirectionTrendsComponent, DirectionEnclosuresComponent, DirectionAlertsComponent, DirectionManagementComponent],
  templateUrl: './direction.component.html',
  styleUrl: './direction.component.css',
})
export class DirectionComponent implements OnInit {
  readonly role = getRole('direction');
  private readonly dashboardService = inject(DirectionDashboardService);
  occupancy: TrendItem[] = [];
  enclosures: DirectionEnclosure[] = [];
  alerts: AlertView[] = [];
  animalCount = 0;
  capacity = 0;
  sensorCount = 0;

  ngOnInit(): void {
    this.dashboardService.load().subscribe((dashboard) => {
      this.occupancy = dashboard.occupancy;
      this.enclosures = dashboard.enclosures;
      this.alerts = dashboard.alerts;
      this.animalCount = dashboard.animalCount;
      this.capacity = dashboard.capacity;
      this.sensorCount = dashboard.sensors.length;
    });
  }
}
