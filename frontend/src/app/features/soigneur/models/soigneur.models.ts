import type { AlertView } from '../../../core/models/monitoring.models';
import type { AnimalView, EnclosureView } from '../../../core/models/registry.models';

export type HabitatView = {
  code: string;
  name: string;
  status: string;
  image: string | null;
  summary: string;
  health: { label: string; tone: string };
  condition: { label: string; tone: string };
  next: string;
};

export type FieldTask = {
  time: string;
  title: string;
  meta: string;
  priority: boolean;
  completed: boolean;
};

export type SoigneurSummary = {
  habitatCount: number;
  animalCount: number;
  monitoredAnimalCount: number;
  completedTaskCount: number;
  taskCount: number;
  activeHabitatCount: number;
  activeAlertCount: number;
  outOfNormalRangeAlertCount: number;
  onSiteCheckAlertCount: number;
};

export type SoigneurDashboard = {
  enclosures: EnclosureView[];
  animals: AnimalView[];
  habitats: HabitatView[];
  tasks: FieldTask[];
  alerts: AlertView[];
  summary: SoigneurSummary;
};