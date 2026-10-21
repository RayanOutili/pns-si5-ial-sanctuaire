import { Component, Input } from "@angular/core";
import { IconComponent } from "../../../../shared/ui/icon/icon.component";

@Component({
  selector: "app-veterinaire-animal-header",
  standalone: true,
  imports: [IconComponent],
  templateUrl: "./veterinaire-animal-header.component.html",
  styleUrl: "./veterinaire-animal-header.component.css",
})
export class VeterinaireAnimalHeaderComponent {
  @Input({ required: true }) steps: string[] = [];
}
