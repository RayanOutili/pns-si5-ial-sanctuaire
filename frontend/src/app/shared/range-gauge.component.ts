import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { IconComponent } from './icon.component';
import { formatMeasurementTime, type IconName, type Tone } from '../core/wording';

/** une mesure posée sur sa plage normale pour voir tout de suite si c'est grave */
@Component({
  selector: 'app-range-gauge',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="ligne petit fort discret tete" [style.color]="color()">
      <app-icon [name]="icon()" [size]="18" /><span class="discret">{{ label() }}</span>
    </div>
    @if (value() !== null) {
      <div class="valeur" [style.color]="color()">{{ shown() }}<small>{{ unit() }}</small></div>
      @if (min() !== null) {
        <div class="piste">
          <span class="zone" [style.left.%]="pos(min()!)" [style.width.%]="pos(max()!) - pos(min()!)"></span>
          <span class="repere" [style.left.%]="pos(value()!)" [style.background]="markColor()"></span>
        </div>
      }
    } @else {
      <div class="valeur absente">pas de mesure</div>
    }
    <div class="ligne bas-jauge">
      <span class="petit discret">{{ note() }}</span>
      @if (timeText(); as t) {
        <span class="petit discret heure-releve">relevé {{ t }}</span>
      }
    </div>
  `,
  styles: `
    :host { display: flex; flex-direction: column; gap: 8px; width: 160px; }
    .tete { gap: 8px; }
    .valeur { font-size: 26px; line-height: 30px; font-weight: 800; letter-spacing: -0.01em; }
    .valeur small { font-size: 15px; font-weight: 700; color: var(--encre-secondaire); margin-left: 3px; }
    .valeur.absente { font-size: 17px; color: var(--encre-secondaire); }
    .piste { position: relative; height: 16px; }
    .piste::before { content: ""; position: absolute; left: 0; right: 0; top: 4px; height: 8px; border-radius: 4px; background: var(--fond-brume); }
    .zone { position: absolute; top: 4px; height: 8px; border-radius: 4px; background: var(--statut-normal-vif); }
    .repere { position: absolute; top: 0; width: 16px; height: 16px; margin-left: -8px; border-radius: 50%; border: 3px solid var(--fond-carte); box-shadow: 0 0 0 1px rgba(9, 35, 48, 0.08); }
    .bas-jauge { justify-content: space-between; gap: 4px; flex-wrap: wrap; }
    .heure-releve { font-weight: 600; color: var(--encre-principale); }
  `,
})
export class RangeGaugeComponent {
  readonly label = input.required<string>();
  readonly icon = input<IconName>('capteur');
  readonly value = input<number | null>(null);
  readonly unit = input('');
  readonly min = input<number | null>(null);
  readonly max = input<number | null>(null);
  readonly tone = input<Tone>('normal');
  readonly recordedAt = input<string | null>(null);

  readonly timeText = computed(() => {
    const at = this.recordedAt();
    if (!at) return null;
    return formatMeasurementTime(at);
  });

  readonly shown = computed(() => this.value()?.toLocaleString('fr-FR', { maximumFractionDigits: 2 }) ?? '');
  readonly color = computed(() => (this.tone() === 'normal' ? null : `var(--statut-${this.tone()})`));
  readonly markColor = computed(() => (this.tone() === 'normal' ? 'var(--nuit-profonde)' : `var(--statut-${this.tone()}-vif)`));
  readonly note = computed(() => {
    const min = this.min();
    const max = this.max();
    if (min === null || max === null) return 'aucune plage normale réglée';
    return `normale entre ${fr(min)} et ${fr(max)} ${this.unit()}`;
  });

  // la piste montre la plage avec une marge de chaque côté pour que l'écart se voie
  pos(v: number): number {
    const min = this.min() ?? 0;
    const max = this.max() ?? 1;
    const margin = (max - min) * 0.8 || 1;
    const lo = min - margin;
    const hi = max + margin;
    return Math.max(0, Math.min(100, ((v - lo) / (hi - lo)) * 100));
  }
}

function fr(n: number): string {
  return n.toLocaleString('fr-FR', { maximumFractionDigits: 2 });
}
