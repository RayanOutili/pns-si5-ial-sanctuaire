import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import type { OwlState } from '../core/wording';

/** la chouette veilleuse Hulotte qui montre l'état de la surveillance */
@Component({
  selector: 'app-owl',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg viewBox="0 0 64 64" [attr.width]="size()" [attr.height]="size()" role="img" [attr.aria-label]="label()">
      <path class="corps" d="M14 20 L18 6 L26 15 Q32 12.5 38 15 L46 6 L50 20 Q57 30 54.5 42 Q51 58 32 59 Q13 58 9.5 42 Q7 30 14 20Z" />
      <path class="plumes" d="M20 47 Q24 50.5 28 47 M30 51 Q34 54.5 38 51 M36 46 Q40 49.5 44 46" />
      @switch (state()) {
        @case ('veille') {
          <circle class="blanc" cx="23" cy="29" r="9.5" /><circle class="blanc" cx="41" cy="29" r="9.5" />
          <circle class="or" cx="23" cy="29" r="5.5" /><circle class="or" cx="41" cy="29" r="5.5" />
          <circle class="pupille" cx="23" cy="29" r="2.6" /><circle class="pupille" cx="41" cy="29" r="2.6" />
        }
        @case ('alerte') {
          <circle class="blanc" cx="23" cy="29" r="10.5" /><circle class="blanc" cx="41" cy="29" r="10.5" />
          <circle class="corail" cx="23" cy="29" r="7" /><circle class="corail" cx="41" cy="29" r="7" />
          <circle class="pupille" cx="23" cy="29" r="3" /><circle class="pupille" cx="41" cy="29" r="3" />
          <path class="sourcils" d="M13 16 L28 21 M51 16 L36 21" />
        }
        @case ('endormie') {
          <path class="paupieres" d="M15 30 Q23 36 31 30 M33 30 Q41 36 49 30" />
          <path class="zzz" d="M50 4 h7 l-7 8 h7 M58 14 h5 l-5 6 h5" />
        }
      }
      <path class="or" d="M28.5 37 L32 43 L35.5 37Z" />
    </svg>
  `,
  styles: `
    :host { display: inline-flex; flex: none; }
    .corps { fill: var(--nuit-claire); }
    .plumes, .paupieres, .zzz { fill: none; stroke: var(--nuit-texte); stroke-linecap: round; stroke-linejoin: round; }
    .plumes, .zzz { stroke-width: 2.2; }
    .paupieres { stroke-width: 3; }
    .blanc { fill: var(--fond-carte); }
    .or { fill: var(--accent-or); }
    .corail { fill: var(--statut-critique-vif); }
    .pupille { fill: var(--nuit-profonde); }
    .sourcils { stroke: var(--fond-carte); stroke-width: 3; stroke-linecap: round; }
  `,
})
export class OwlComponent {
  readonly state = input<OwlState>('veille');
  readonly size = input(64);

  label(): string {
    return { veille: 'Hulotte veille', alerte: 'Hulotte s\'inquiète', endormie: 'Hulotte s\'est endormie' }[this.state()];
  }
}
