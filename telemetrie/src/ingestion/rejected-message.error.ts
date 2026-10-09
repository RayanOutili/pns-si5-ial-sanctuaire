// pourquoi un message est rejeté
// unreadable pour un format qu'on ne comprend pas
// unknown_sensor pour un capteur absent du registre ou déclaré pour une autre grandeur
// inconsistent pour une valeur ou une date impossible
export type RejectionKind = 'unreadable' | 'unknown_sensor' | 'inconsistent';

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
