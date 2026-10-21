import { Component, Input } from "@angular/core";
import type { TrendItem } from "../../mocks/direction.mock";

@Component({
  selector: "app-direction-trends",
  standalone: true,
  templateUrl: "./direction-trends.component.html",
  styleUrl: "./direction-trends.component.css",
})
export class DirectionTrendsComponent {
  @Input({ required: true }) occupancy: TrendItem[] = [];
  @Input() animalCount = 0;
  @Input() capacity = 0;
  @Input() activeIncidentCount = 0;

  get occupancyPercent(): number {
    return this.capacity ? Math.round((this.animalCount / this.capacity) * 100) : 0;
  }
}
