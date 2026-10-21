import { Component, Input } from "@angular/core";
import { IconComponent } from "../../../../shared/ui/icon/icon.component";
import type { AlertView } from "../../../../core/models/monitoring.models";

@Component({
  selector: "app-direction-alerts",
  standalone: true,
  imports: [IconComponent],
  templateUrl: "./direction-alerts.component.html",
  styleUrl: "./direction-alerts.component.css",
})
export class DirectionAlertsComponent {
  @Input({ required: true }) alerts: AlertView[] = [];
}
