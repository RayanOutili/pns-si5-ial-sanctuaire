import { Component, Input } from "@angular/core";
import { IconComponent } from "../../../../shared/ui/icon/icon.component";
import type { AnimalView, EnclosureView } from "../../../../core/models/registry.models";
import type { MonitoringProfile } from "../../../../core/models/surveillance.models";

@Component({
  selector: "app-veterinaire-care-panel",
  standalone: true,
  imports: [IconComponent],
  templateUrl: "./veterinaire-care-panel.component.html",
  styleUrl: "./veterinaire-care-panel.component.css",
})
export class VeterinaireCarePanelComponent {
  @Input() animal: AnimalView | null = null;
  @Input() enclosure: EnclosureView | null = null;
  @Input() profile: MonitoringProfile | null = null;

  get temperatureThreshold(): number {
    return this.profile?.ranges['temperature']?.max ?? 39;
  }
}
