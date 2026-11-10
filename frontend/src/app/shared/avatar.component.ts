import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

const TONES = ['canard', 'or', 'vert', 'corail', 'violet'];

/** l'initiale d'un animal ou d'une personne dans une forme de galet */
@Component({
  selector: 'app-avatar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span [class]="tone()" [style.width.px]="size()" [style.height.px]="size()" [style.font-size.px]="size() * 0.55">{{ letter() }}</span>`,
  styles: `
    :host { display: inline-flex; flex: none; }
    span { display: grid; place-items: center; font-family: var(--police-titre); border-radius: 52% 48% 55% 45% / 50% 55% 45% 50%; }
    .canard { background: var(--donnee-canard-clair); color: var(--donnee-canard); }
    .or { background: var(--accent-or-clair); color: var(--statut-attention); }
    .vert { background: var(--statut-normal-clair); color: var(--statut-normal); }
    .corail { background: var(--statut-critique-clair); color: var(--statut-critique); }
    .violet { background: var(--action-violet-clair); color: var(--action-violet); }
    .nuit { background: var(--accent-or); color: var(--nuit-profonde); }
  `,
})
export class AvatarComponent {
  readonly name = input.required<string>();
  readonly size = input(40);
  readonly night = input(false);
  readonly letter = computed(() => this.name().charAt(0).toUpperCase());
  // la teinte dépend du nom pour qu'un animal garde toujours la même
  readonly tone = computed(() => {
    if (this.night()) return 'nuit';
    const sum = [...this.name()].reduce((total, c) => total + c.charCodeAt(0), 0);
    return TONES[sum % TONES.length];
  });
}
