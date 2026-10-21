import { Component, Input } from "@angular/core";
import type { Enclosure } from "../../mocks/direction.mock";

@Component({
  selector: "app-direction-enclosures",
  standalone: true,
  templateUrl: "./direction-enclosures.component.html",
  styleUrl: "./direction-enclosures.component.css",
})
export class DirectionEnclosuresComponent {
  @Input({ required: true }) enclosures: Enclosure[] = [];
}
