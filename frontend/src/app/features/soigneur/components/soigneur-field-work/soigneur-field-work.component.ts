import { Component, Input } from "@angular/core";
import { IconComponent } from "../../../../shared/ui/icon/icon.component";
import type { TaskMock } from "../../mocks/soigneur.mock";

@Component({
  selector: "app-soigneur-field-work",
  standalone: true,
  imports: [IconComponent],
  templateUrl: "./soigneur-field-work.component.html",
  styleUrl: "./soigneur-field-work.component.css",
})
export class SoigneurFieldWorkComponent {
  @Input({ required: true }) tasks: TaskMock[] = [];
}
