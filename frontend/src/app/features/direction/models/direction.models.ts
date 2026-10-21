import type { AlertView } from '../../../core/models/monitoring.models';
import type { EnclosureView } from '../../../core/models/registry.models';
import type { SensorView } from '../../../core/models/sensor.models';
import type { TrendItem } from '../mocks/direction.mock';

export type DirectionEnclosure = {
  code: string;
  name: string;
  count: string;
  animals: string;
  keeper: string;
  tone: string;
};

export type DirectionDashboard = {
  enclosures: DirectionEnclosure[];
  alerts: AlertView[];
  sensors: SensorView[];
  occupancy: TrendItem[];
  animalCount: number;
  capacity: number;
};

export function toDirectionEnclosure(enclosure: EnclosureView): DirectionEnclosure {
  const occupancy = enclosure.animals.length;
  return {
    code: enclosure.id,
    name: enclosure.name,
    count: `${occupancy}/${enclosure.capacity}`,
    animals: `${occupancy} anim${occupancy > 1 ? 'aux' : 'al'}`,
    keeper: enclosure.keepers.join(', ') || 'Aucun soigneur affecté',
    tone: occupancy >= enclosure.capacity ? 'warning' : 'success',
  };
}