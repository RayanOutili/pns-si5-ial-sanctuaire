import { Routes } from "@angular/router";
import { DirectionComponent } from "./features/direction/direction.component";
import { SoigneurComponent } from "./features/soigneur/soigneur.component";
import { VeterinaireComponent } from "./features/veterinaire/veterinaire.component";
import { AnimalListComponent } from "./shared/ui/components/animal-list/animal-list.component";
import { EnclosureListComponent } from "./shared/ui/components/enclosure-list/enclosure-list.component";

export const routes: Routes = [
  { path: "animals-list", component: AnimalListComponent, data: { role: "soigneur" } },
  { path: "enclosures-list", component: EnclosureListComponent, data: { role: "soigneur" } },
  { path: "veterinaire", component: AnimalListComponent, data: { role: "veterinaire" } },
  { path: "veterinaire/animaux/:animalId", component: VeterinaireComponent, data: { role: "veterinaire" } },
  { path: "direction", component: DirectionComponent },
  { path: "soigneur", component: SoigneurComponent },
  { path: "", redirectTo: "soigneur", pathMatch: "full" },
  { path: "**", redirectTo: "soigneur" },
];
