import { Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { LayoutComponent } from '../../../../core/layout/main-layout/layout.component';
import { getRole, roles } from '../../../../core/mocks/roles.mock';
import type { Role } from '../../../../core/models/roles';
import { RegistryApiService } from '../../../../core/services/registry-api.service';
import type { EnclosureView } from '../../../../core/models/registry.models';

@Component({
  selector: 'app-enclosure-list',
  standalone: true,
  imports: [LayoutComponent],
  templateUrl: './enclosure-list.component.html',
  styleUrl: './enclosure-list.component.css',
})
export class EnclosureListComponent implements OnInit {
  role = getRole('soigneur');
  private readonly registryApi = inject(RegistryApiService);
  private readonly route = inject(ActivatedRoute);
  enclosures: EnclosureView[] = [];

  ngOnInit(): void {
    const routeRole = this.route.snapshot.queryParamMap.get('role') ?? this.route.snapshot.data['role'];
    if (roles.some((role) => role.id === routeRole)) {
      this.role = getRole(routeRole as Role['id']);
    }

    this.registryApi.listEnclosures().subscribe((enclosures) => {
      this.enclosures = enclosures;
    });
  }
}