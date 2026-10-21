import { Component, Input } from "@angular/core";
import { DatePipe } from "@angular/common";
import { IconComponent } from "../../../../shared/ui/icon/icon.component";
import type { FieldTask } from "../../models/soigneur.models";
import type { AlertView } from "../../../../core/models/monitoring.models";

@Component({
  selector: "app-soigneur-field-work",
  standalone: true,
  imports: [IconComponent, DatePipe],
  templateUrl: "./soigneur-field-work.component.html",
  styleUrl: "./soigneur-field-work.component.css",
})
export class SoigneurFieldWorkComponent {
  @Input({ required: true }) tasks: FieldTask[] = [];
  @Input({ required: true }) alerts: AlertView[] = [];

  get completedTaskCount(): number {
    return this.tasks.filter((task) => task.completed).length;
  }

  get pendingTaskCount(): number {
    return this.tasks.length - this.completedTaskCount;
  }
}
