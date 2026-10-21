import { Routes } from "@angular/router";
import { DirectionComponent } from "./features/direction/direction.component";
import { SoigneurComponent } from "./features/soigneur/soigneur.component";
import { VeterinaireComponent } from "./features/veterinaire/veterinaire.component";

export const routes: Routes = [
  { path: "veterinaire", component: VeterinaireComponent },
  { path: "direction", component: DirectionComponent },
  { path: "soigneur", component: SoigneurComponent },
  { path: "", redirectTo: "soigneur", pathMatch: "full" },
  { path: "**", redirectTo: "soigneur" },
];
