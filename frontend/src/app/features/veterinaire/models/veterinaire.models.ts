import type { AlertView } from '../../../core/models/monitoring.models';
import type { AnimalView, EnclosureView } from '../../../core/models/registry.models';
import type { MonitoringProfile } from '../../../core/models/surveillance.models';
import type { MedicalHistoryEntry } from '../mocks/veterinaire.mock';

export type VeterinaireDashboard = {
  animal: AnimalView;
  enclosure: EnclosureView | null;
  alerts: AlertView[];
  profile: MonitoringProfile | null;
  history: MedicalHistoryEntry[];
};