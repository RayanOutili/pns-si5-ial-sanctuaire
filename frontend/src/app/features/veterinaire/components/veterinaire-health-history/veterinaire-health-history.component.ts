import { Component, Input } from "@angular/core";
import type { MonitoringProfile } from "../../../../core/models/surveillance.models";
import { history } from "../../mocks/veterinaire.mock";

@Component({
  selector: "app-veterinaire-health-history",
  standalone: true,
  templateUrl: "./veterinaire-health-history.component.html",
  styleUrl: "./veterinaire-health-history.component.css",
})
export class VeterinaireHealthHistoryComponent {
  @Input() profile: MonitoringProfile | null = null;

  readonly fallbackHistory = history;

  get temperatureThreshold(): number {
    return this.profile?.ranges['temperature']?.max ?? 39;
  }
}
