import { Component, Input } from "@angular/core";
import type { MedicalHistoryEntry } from "../../mocks/veterinaire.mock";

@Component({
  selector: "app-veterinaire-health-history",
  standalone: true,
  templateUrl: "./veterinaire-health-history.component.html",
  styleUrl: "./veterinaire-health-history.component.css",
})
export class VeterinaireHealthHistoryComponent {
  @Input({ required: true }) history: MedicalHistoryEntry[] = [];
}
