import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import type { Alert } from '../core/api/models';
import { alertFollowUp, alertIcon, alertSentence, alertTitle, alertTone, type Names } from '../core/wording';
import { IconComponent } from './icon.component';
import { StatusBadgeComponent } from './status-badge.component';

/** une alerte écrite comme le message d'un collègue avec une seule action possible */
@Component({
  selector: 'app-alert-card',
  standalone: true,
  imports: [IconComponent, StatusBadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="tuile" [class]="tone()"><app-icon [name]="icon()" [size]="24" /></div>
    <div class="milieu">
      <div class="haut"><span class="titre-carte">{{ title() }}</span><app-status-badge [tone]="tone()" /></div>
      <p class="discret">{{ sentence() }}</p>
      <span class="petit discret">{{ followUp() }}</span>
    </div>
    @if (alert().status === 'OPEN') {
      <button class="btn" [class.btn-principal]="tone() === 'critique'" [class.btn-secondaire]="tone() !== 'critique'"
              [disabled]="busy()" (click)="acknowledge.emit(alert())">
        Je m'en occupe <app-icon name="chevron" [size]="16" />
      </button>
    } @else {
      <button class="btn btn-secondaire" [disabled]="busy()" (click)="resolve.emit(alert())">
        C'est réglé <app-icon name="chevron" [size]="16" />
      </button>
    }
  `,
  styles: `
    :host { background: var(--fond-carte); border-radius: 20px; padding: 18px 22px 18px 18px; box-shadow: var(--ombre-carte); display: flex; gap: 16px; align-items: center; }
    .tuile { width: 52px; height: 52px; border-radius: 16px; display: grid; place-items: center; flex: none; }
    .critique { background: var(--statut-critique-clair); color: var(--statut-critique); }
    .attention { background: var(--statut-attention-clair); color: var(--statut-attention); }
    .en-cours { background: var(--statut-en-cours-clair); color: var(--statut-en-cours); }
    .muet { background: var(--statut-muet-clair); color: var(--statut-muet); }
    .milieu { flex: 1; display: flex; flex-direction: column; gap: 6px; }
    .haut { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
  `,
})
export class AlertCardComponent {
  readonly alert = input.required<Alert>();
  readonly names = input.required<Names>();
  readonly busy = input(false);
  readonly acknowledge = output<Alert>();
  readonly resolve = output<Alert>();

  readonly tone = computed(() => alertTone(this.alert()));
  readonly icon = computed(() => alertIcon(this.alert()));
  readonly title = computed(() => alertTitle(this.alert()));
  readonly sentence = computed(() => alertSentence(this.alert(), this.names()));
  readonly followUp = computed(() => alertFollowUp(this.alert()));
}
