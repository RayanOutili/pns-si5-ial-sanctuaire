import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import type { IconName } from '../core/wording';

/** les icônes au trait rond de la DA dessinées en ligne pour prendre la couleur du texte */
@Component({
  selector: 'app-icon',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg viewBox="0 0 24 24" [attr.width]="size()" [attr.height]="size()" aria-hidden="true">
      @switch (name()) {
        @case ('thermometre') { <path d="M14 14.8V4a2 2 0 0 0-4 0v10.8a4 4 0 1 0 4 0z" /> }
        @case ('balance') { <path d="M12 3v18M5 21h14M7 7h10M7 7l-3 7a3 3 0 0 0 6 0zM17 7l-3 7a3 3 0 0 0 6 0z" /> }
        @case ('porte') { <path d="M14 3H6v18h8" /><path d="M14 3l5 2v14l-5 2z" /><path d="M11 12h.01" /> }
        @case ('muet') { <path d="M2 2l20 20M8.5 16.4a5 5 0 0 1 7 0M5 12.9a10 10 0 0 1 5.2-2.8M19 12.9a10 10 0 0 0-2.3-1.6M12 20h.01" /> }
        @case ('alerte') { <path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z" /><path d="M12 9v4M12 17h.01" /> }
        @case ('capteur') { <circle cx="12" cy="12" r="2" /><path d="M16.2 7.8a6 6 0 0 1 0 8.4M7.8 16.2a6 6 0 0 1 0-8.4M19.1 4.9a10 10 0 0 1 0 14.2M4.9 19.1a10 10 0 0 1 0-14.2" /> }
        @case ('chevron') { <path d="m9 18 6-6-6-6" /> }
        @case ('bas') { <path d="m6 9 6 6 6-6" /> }
        @case ('dossier') { <rect x="8" y="2" width="8" height="4" rx="1" /><path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2" /><path d="M9 12h6M9 16h4" /> }
        @case ('stethoscope') { <path d="M5 3v6a5 5 0 0 0 10 0V3" /><path d="M10 14v2a5 5 0 0 0 10 0v-2" /><circle cx="20" cy="12" r="2" /> }
        @case ('repas') { <path d="M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2M7 2v20M21 15V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2h3zm0 0v7" /> }
        @case ('patte') { <circle cx="11" cy="4.5" r="2" /><circle cx="18" cy="8.5" r="2" /><circle cx="4.5" cy="8.5" r="2" /><path d="M7.5 15c0-2.6 2-4.8 4.5-4.8s4.5 2.2 4.5 4.8c0 2.2-1.6 3.6-4.5 3.6S7.5 17.2 7.5 15z" /> }
        @case ('valider') { <path d="M20 6 9 17l-5-5" /> }
        @case ('goutte') { <path d="M12 2.7 6.3 9.1a7.5 7.5 0 1 0 11.4 0z" /> }
        @case ('position') { <path d="M12 21s-7-6.2-7-11.5a7 7 0 0 1 14 0C19 14.8 12 21 12 21z" /><circle cx="12" cy="9.5" r="2.5" /> }
        @case ('equipe') { <circle cx="9" cy="7" r="4" /><path d="M3 21v-2a4 4 0 0 1 4-4h4a4 4 0 0 1 4 4v2M16 3.1a4 4 0 0 1 0 7.8M21 21v-2a4 4 0 0 0-3-3.9" /> }
      }
    </svg>
  `,
  styles: `
    :host { display: inline-flex; flex: none; }
    svg { fill: none; stroke: currentColor; stroke-width: 2.2; stroke-linecap: round; stroke-linejoin: round; }
  `,
})
export class IconComponent {
  readonly name = input.required<IconName>();
  readonly size = input(22);
}
