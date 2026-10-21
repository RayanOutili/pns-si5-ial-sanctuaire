import { Component, OnInit, inject } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { IconComponent } from "../../../../shared/ui/icon/icon.component";
import { RegistryApiService } from "../../../../core/services/registry-api.service";
import type { EnclosureView } from "../../../../core/models/registry.models";

@Component({
  selector: "app-direction-management",
  standalone: true,
  imports: [IconComponent, FormsModule],
  templateUrl: "./direction-management.component.html",
  styleUrl: "./direction-management.component.css",
})
export class DirectionManagementComponent implements OnInit {
  private readonly registryApi = inject(RegistryApiService);

  animal = {
    id: "",
    name: "",
    species: "",
    enclosureId: "",
    sex: "UNKNOWN" as "FEMALE" | "MALE" | "UNKNOWN",
    birthDate: "",
    arrivalDate: "",
  };

  enclosure = {
    id: "",
    name: "",
    type: "terrestrial" as "terrestrial" | "aquatic" | "aviary",
    capacity: null as number | null,
  };

  animalSubmitted = false;
  enclosureSubmitted = false;
  enclosures: EnclosureView[] = [];
  animalError = "";
  enclosureError = "";

  ngOnInit(): void {
    this.registryApi.listEnclosures().subscribe((enclosures) => {
      this.enclosures = enclosures;
    });
  }

  submitAnimal(): void {
    this.animalError = "";
    this.registryApi.createAnimal({
      ...this.animal,
      birthDate: this.animal.birthDate || null,
    }).subscribe({
      next: () => {
        this.animalSubmitted = true;
        this.animal = { id: "", name: "", species: "", enclosureId: "", sex: "UNKNOWN", birthDate: "", arrivalDate: "" };
      },
      error: () => {
        this.animalError = "Impossible d’ajouter cet animal. Vérifiez son identifiant et son enclos.";
      },
    });
  }

  submitEnclosure(): void {
    this.enclosureError = "";
    this.registryApi.createEnclosure({
      ...this.enclosure,
      capacity: Number(this.enclosure.capacity),
    }).subscribe({
      next: (createdEnclosure) => {
        this.enclosureSubmitted = true;
        this.enclosures = [...this.enclosures, createdEnclosure];
        this.enclosure = { id: "", name: "", type: "terrestrial", capacity: null };
      },
      error: () => {
        this.enclosureError = "Impossible d’ajouter cet enclos. Vérifiez son identifiant et sa capacité.";
      },
    });
  }
}
