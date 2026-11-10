import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import type { SeriesPoint } from '../core/api/models';

const W = 780;
const H = 200;
const LEFT = 52;

/** la courbe d'une grandeur sur plusieurs jours posée sur sa plage normale */
@Component({
  selector: 'app-weight-chart',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg [attr.viewBox]="'0 0 ' + (W + LEFT) + ' ' + (H + 30)" width="100%" role="img" [attr.aria-label]="label()">
      @if (band(); as b) {
        <rect [attr.x]="LEFT" [attr.y]="b.y" [attr.width]="W" [attr.height]="b.h" rx="12" class="plage" />
        <text [attr.x]="LEFT + 12" [attr.y]="b.y + 20" class="plage-texte">plage normale</text>
      }
      @for (tick of ticks(); track tick.value) {
        <line [attr.x1]="LEFT" [attr.x2]="LEFT + W" [attr.y1]="tick.y" [attr.y2]="tick.y" class="grille" />
        <text x="0" [attr.y]="tick.y + 4" class="axe">{{ tick.text }}</text>
      }
      <polyline [attr.points]="line()" class="serie" />
      @if (last(); as l) {
        <circle [attr.cx]="l.x" [attr.cy]="l.y" r="7" class="point" />
      }
      @for (d of dates(); track d.x) {
        <text [attr.x]="d.x" [attr.y]="H + 26" class="axe" [attr.text-anchor]="d.anchor">{{ d.text }}</text>
      }
    </svg>
  `,
  styles: `
    :host { display: block; }
    .plage { fill: var(--statut-normal-clair); }
    .plage-texte { font-size: 12px; font-weight: 800; fill: var(--statut-normal); font-family: var(--police-texte); }
    .grille { stroke: var(--trait-doux); }
    .axe { font-size: 13px; fill: var(--encre-secondaire); font-family: var(--police-texte); }
    .serie { fill: none; stroke: var(--donnee-canard); stroke-width: 3; stroke-linecap: round; stroke-linejoin: round; }
    .point { fill: var(--donnee-canard); stroke: var(--fond-carte); stroke-width: 3; }
  `,
})
export class WeightChartComponent {
  readonly points = input.required<SeriesPoint[]>();
  readonly min = input<number | null>(null);
  readonly max = input<number | null>(null);
  readonly unit = input('kg');
  readonly W = W;
  readonly H = H;
  readonly LEFT = LEFT;

  // l'échelle englobe la plage normale et toutes les valeurs avec un peu d'air
  private readonly scale = computed(() => {
    const values = this.points().map((p) => p.moyenne);
    const all = [...values, ...[this.min(), this.max()].filter((v): v is number => v !== null)];
    const lo = Math.min(...all);
    const hi = Math.max(...all);
    const pad = (hi - lo) * 0.1 || 1;
    return { lo: lo - pad, hi: hi + pad };
  });

  private y(v: number): number {
    const { lo, hi } = this.scale();
    return H - ((v - lo) / (hi - lo)) * H;
  }

  private x(i: number): number {
    const n = this.points().length;
    return LEFT + (n > 1 ? (i * W) / (n - 1) : W);
  }

  // moins de deux jours de points donc une courbe heure par heure
  private readonly hourly = computed(() => {
    const pts = this.points();
    return pts.length > 1 && new Date(pts[pts.length - 1].date).getTime() - new Date(pts[0].date).getTime() < 2 * 86_400_000;
  });

  readonly label = computed(() => `Courbe sur ${this.points().length} ${this.hourly() ? 'heures' : 'jours'}`);
  readonly line = computed(() => this.points().map((p, i) => `${this.x(i)},${this.y(p.moyenne)}`).join(' '));
  readonly last = computed(() => {
    const pts = this.points();
    return pts.length ? { x: this.x(pts.length - 1), y: this.y(pts[pts.length - 1].moyenne) } : null;
  });
  readonly band = computed(() => {
    const min = this.min();
    const max = this.max();
    if (min === null || max === null) return null;
    return { y: this.y(max), h: this.y(min) - this.y(max) };
  });
  readonly ticks = computed(() => {
    const { lo, hi } = this.scale();
    return [lo, (lo + hi) / 2, hi].map((v) => {
      const rounded = Math.round(v * 10) / 10;
      return { value: rounded, y: this.y(rounded), text: `${rounded.toLocaleString('fr-FR')} ${this.unit()}` };
    });
  });
  readonly dates = computed(() => {
    const pts = this.points();
    if (!pts.length) return [];
    const picks = [0, Math.floor((pts.length - 1) / 2), pts.length - 1];
    return [...new Set(picks)].map((i, k, all) => ({
      x: this.x(i),
      anchor: k === 0 ? 'start' : k === all.length - 1 ? 'end' : 'middle',
      text: this.hourly()
        ? new Date(pts[i].date).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })
        : new Date(pts[i].date).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' }),
    }));
  });
}
