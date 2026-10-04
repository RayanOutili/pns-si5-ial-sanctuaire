// Levée quand un message capteur ne peut pas devenir une mesure valable
export class RejectedMessageError extends Error {
  constructor(reason: string) {
    super(reason);
    this.name = 'RejectedMessageError';
  }
}
