// pourquoi un message est rejeté
// unreadable pour un format qu'on ne comprend pas
// unknown_sensor pour un capteur absent du registre ou déclaré pour une autre grandeur
// inconsistent pour une valeur ou une date impossible
// out_of_sensor_range pour une valeur hors de ce que le capteur sait mesurer
export type RejectionKind =
  | 'unreadable'
  | 'unknown_sensor'
  | 'inconsistent'
  | 'out_of_sensor_range';

// Levée quand un message capteur ne peut pas devenir une mesure valable
export class RejectedMessageError extends Error {
  constructor(
    reason: string,
    readonly kind: RejectionKind = 'unreadable',
  ) {
    super(reason);
    this.name = 'RejectedMessageError';
  }
}
