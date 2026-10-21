import { Component } from "@angular/core";
import { IconComponent } from "../../shared/ui/icon/icon.component";
import { LayoutComponent } from "../../core/layout/main-layout/layout.component";
import { getRole } from "../../core/mocks/roles.mock";
import { history, steps, tabs } from "./mocks/veterinaire.mock";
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
export class VeterinaireComponent {
  readonly role = getRole("veterinaire");
  readonly steps = steps;
  readonly history = history;
  readonly tabs = tabs;
}
