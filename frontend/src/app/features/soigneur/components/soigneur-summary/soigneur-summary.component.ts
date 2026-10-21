import { Component, inject, Input } from "@angular/core";
import { IconComponent } from "../../../../shared/ui/icon/icon.component";
import type { SoigneurSummary } from "../../models/soigneur.models";
import { Router } from "@angular/router";

@Component({
  selector: "app-soigneur-summary",
  standalone: true,
  imports: [IconComponent],
  templateUrl: "./soigneur-summary.component.html",
  styleUrl: "./soigneur-summary.component.css",
})
export class SoigneurSummaryComponent {
  @Input({ required: true }) summary!: SoigneurSummary;

  private router: Router = inject(Router);

  navigateToAnimalList() {
    this.router.navigate(["/animals-list"]);
  }
}
