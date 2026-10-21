import { Component, OnInit, inject } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ActivatedRoute } from '@angular/router';
import { LayoutComponent } from '../../../../core/layout/main-layout/layout.component';
import { getRole, roles } from '../../../../core/mocks/roles.mock';
import type { Role } from '../../../../core/models/roles';
import { RegistryApiService } from '../../../../core/services/registry-api.service';
import type { AnimalView } from '../../../../core/models/registry.models';

@Component({
  selector: 'app-animal-list',
  standalone: true,
  imports: [LayoutComponent, RouterLink, NgTemplateOutlet],
  templateUrl: './animal-list.component.html',
  styleUrl: './animal-list.component.css',
})
export class AnimalListComponent implements OnInit {
  role = getRole('soigneur');
  private readonly registryApi = inject(RegistryApiService);
  private readonly route = inject(ActivatedRoute);
  animals: AnimalView[] = [];

  get canOpenMedicalFile(): boolean {
    return this.role.id === 'veterinaire';
  }

  ngOnInit(): void {
    const routeRole = this.route.snapshot.queryParamMap.get('role') ?? this.route.snapshot.data['role'];
    if (roles.some((role) => role.id === routeRole)) {
      this.role = getRole(routeRole as Role['id']);
    }

    this.registryApi.listAnimals().subscribe((animals) => {
      this.animals = animals;
    });
  }
}