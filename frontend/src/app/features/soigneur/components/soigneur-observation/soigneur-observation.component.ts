import { Component, Input, OnChanges, SimpleChanges } from "@angular/core";
import { FormsModule } from "@angular/forms";
import type { AnimalView, EnclosureView } from "../../../../core/models/registry.models";

@Component({
  selector: "app-soigneur-observation",
  standalone: true,
  imports: [FormsModule],
  templateUrl: "./soigneur-observation.component.html",
  styleUrl: "./soigneur-observation.component.css",
})
export class SoigneurObservationComponent implements OnChanges {
  @Input({ required: true }) enclosures: EnclosureView[] = [];
  @Input({ required: true }) animals: AnimalView[] = [];

  observation = {
    habitat: "B03",
    animal: "Nala",
    type: "Observation",
    note: "",
  };

  saved = false;

  selectType(type: "Observation" | "Repas"): void {
    this.observation.type = type;
  }

  get selectedEnclosureAnimalCount(): number {
    const selectedEnclosure = this.enclosures.find((enclosure) => enclosure.id === this.observation.habitat);
    return selectedEnclosure ? this.animals.filter((animal) => animal.enclosureId === selectedEnclosure.id).length : 0;
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes["enclosures"] && this.enclosures.length > 0 && !this.enclosures.some((enclosure) => enclosure.id === this.observation.habitat)) {
      this.observation.habitat = this.enclosures[0].id;
    }
    if (changes["animals"] && this.animals.length > 0 && !this.animals.some((animal) => animal.name === this.observation.animal)) {
      this.observation.animal = this.animals[0].name;
    }
  }

  saveObservation(): void {
    this.saved = true;
  }
}
