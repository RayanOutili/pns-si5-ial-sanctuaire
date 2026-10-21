import { Component, Input } from "@angular/core";
import { IconComponent } from "../../../../shared/ui/icon/icon.component";
import type { HabitatView } from "../../models/soigneur.models";

@Component({
  selector: "app-soigneur-habitats",
  standalone: true,
  imports: [IconComponent],
  templateUrl: "./soigneur-habitats.component.html",
  styleUrl: "./soigneur-habitats.component.css",
})
export class SoigneurHabitatsComponent {
  @Input({ required: true }) habitats: HabitatView[] = [];
}
