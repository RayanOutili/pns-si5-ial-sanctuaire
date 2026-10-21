import { Component, Input } from "@angular/core";
import type { DirectionEnclosure } from "../../models/direction.models";

@Component({
  selector: "app-direction-enclosures",
  standalone: true,
  templateUrl: "./direction-enclosures.component.html",
  styleUrl: "./direction-enclosures.component.css",
})
export class DirectionEnclosuresComponent {
  @Input({ required: true }) enclosures: DirectionEnclosure[] = [];
  @Input() animalCount = 0;
}
