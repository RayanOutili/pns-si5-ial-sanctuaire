import { Routes } from '@angular/router';
import { SanctuaryOverviewComponent } from './features/direction/sanctuary-overview.component';
import { KeeperDayComponent } from './features/keeper/keeper-day.component';
import { AnimalRecordsComponent } from './features/vet/animal-records.component';
import { MedicalRecordComponent } from './features/vet/medical-record.component';
import { LoginComponent } from './features/auth/login.component';
import { RegisterComponent } from './features/auth/register.component';
import { authGuard } from './core/auth/auth.guard';
import { StaffManagementComponent } from './features/direction/staff-management.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'soigneur', component: KeeperDayComponent, canActivate: [authGuard], data: { role: 'SOIGNEUR' } },
  { path: 'veterinaire', component: AnimalRecordsComponent, canActivate: [authGuard], data: { role: 'VETERINAIRE' } },
  { path: 'veterinaire/animaux/:animalId', component: MedicalRecordComponent, canActivate: [authGuard], data: { role: 'VETERINAIRE' } },
  { path: 'direction', component: SanctuaryOverviewComponent, canActivate: [authGuard], data: { role: 'DIRECTION' } },
  { path: 'direction/equipe', component: StaffManagementComponent, canActivate: [authGuard], data: { role: 'DIRECTION' } },
  { path: '', redirectTo: 'soigneur', pathMatch: 'full' },
  { path: '**', redirectTo: 'login' },
];
