import { Routes } from '@angular/router';
import { SanctuaryOverviewComponent } from './features/direction/sanctuary-overview.component';
import { KeeperDayComponent } from './features/keeper/keeper-day.component';
import { AnimalRecordsComponent } from './features/vet/animal-records.component';
import { MedicalRecordComponent } from './features/vet/medical-record.component';

export const routes: Routes = [
  { path: 'soigneur', component: KeeperDayComponent },
  { path: 'veterinaire', component: AnimalRecordsComponent },
  { path: 'veterinaire/animaux/:animalId', component: MedicalRecordComponent },
  { path: 'direction', component: SanctuaryOverviewComponent },
  { path: '', redirectTo: 'soigneur', pathMatch: 'full' },
  { path: '**', redirectTo: 'soigneur' },
];
