import { Component, OnInit, inject } from "@angular/core";
import { ActivatedRoute } from '@angular/router';
import { IconComponent } from "../../shared/ui/icon/icon.component";
import { LayoutComponent } from "../../core/layout/main-layout/layout.component";
import { getRole } from "../../core/mocks/roles.mock";
import { steps, tabs } from "./mocks/veterinaire.mock";
import type { AlertView } from '../../core/models/monitoring.models';
import type { AnimalView, EnclosureView } from '../../core/models/registry.models';
import type { MonitoringProfile } from '../../core/models/surveillance.models';
import { VeterinaireDashboardService } from './services/veterinaire-dashboard.service';
import { VeterinaireAnimalHeaderComponent } from "./components/veterinaire-animal-header/veterinaire-animal-header.component";
import { VeterinaireCarePanelComponent } from "./components/veterinaire-care-panel/veterinaire-care-panel.component";
import { VeterinaireHealthHistoryComponent } from "./components/veterinaire-health-history/veterinaire-health-history.component";
import { VeterinaireSignalsComponent } from "./components/veterinaire-signals/veterinaire-signals.component";

@Component({
  selector: "app-veterinaire",
  standalone: true,
  imports: [
    LayoutComponent,
    IconComponent,
    VeterinaireAnimalHeaderComponent,
    VeterinaireSignalsComponent,
    VeterinaireHealthHistoryComponent,
    VeterinaireCarePanelComponent,
  ],
  templateUrl: "./veterinaire.component.html",
  styleUrl: "./veterinaire.component.css",
})
export class VeterinaireComponent implements OnInit {
  readonly role = getRole("veterinaire");
  readonly steps = steps;
  readonly tabs = tabs;
  private readonly dashboardService = inject(VeterinaireDashboardService);
  private readonly route = inject(ActivatedRoute);
  animal: AnimalView | null = null;
  enclosure: EnclosureView | null = null;
  alerts: AlertView[] = [];
  profile: MonitoringProfile | null = null;

  ngOnInit(): void {
    const animalId = this.route.snapshot.paramMap.get('animalId') ?? undefined;
    this.dashboardService.load(animalId).subscribe((dashboard) => {
      if (!dashboard) return;
      this.animal = dashboard.animal;
      this.enclosure = dashboard.enclosure;
      this.alerts = dashboard.alerts;
      this.profile = dashboard.profile;
    });
  }
}
