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
}
