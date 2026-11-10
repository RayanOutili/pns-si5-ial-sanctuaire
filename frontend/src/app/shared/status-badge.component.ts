import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { toneLabel, type Tone } from '../core/wording';

/** une pilule de statut avec une couleur par sens et rien d'autre */
@Component({
  selector: 'app-status-badge',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span [class]="tone()">{{ text() }}</span>`,
  styles: `
    :host { display: inline-flex; }
    span { border-radius: 999px; padding: 4px 12px; font-size: 12px; line-height: 16px; font-weight: 800; white-space: nowrap; }
    .critique { background: var(--statut-critique-clair); color: var(--statut-critique); }
    .attention { background: var(--statut-attention-clair); color: var(--statut-attention); }
    .en-cours { background: var(--statut-en-cours-clair); color: var(--statut-en-cours); }
    .normal { background: var(--statut-normal-clair); color: var(--statut-normal); }
    .muet { background: var(--statut-muet-clair); color: var(--statut-muet); }
  `,
})
export class StatusBadgeComponent {
  readonly tone = input.required<Tone>();
  readonly label = input<string>();
  readonly text = computed(() => this.label() ?? toneLabel(this.tone()));
}
