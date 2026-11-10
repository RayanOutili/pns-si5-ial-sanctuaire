import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { forkJoin, of, timer } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { SanctuaryApi } from '../../core/api/sanctuary-api.service';
import { AuthService } from '../../core/auth/auth.service';
import { Watch } from '../../core/watch.service';
import type { Alert, Animal, Enclosure, Sensor } from '../../core/api/models';
import { Names, longDate, owlMessage, owlState, plural, worstTone } from '../../core/wording';
import { AvatarComponent } from '../../shared/avatar.component';
import { HeaderBandComponent } from '../../shared/header-band.component';
import { IconComponent } from '../../shared/icon.component';
import { OwlComponent } from '../../shared/owl.component';
import { StatusBadgeComponent } from '../../shared/status-badge.component';
import {SPACES} from "../../core/spaces";

/** tous les animaux du refuge pour ouvrir leur dossier médical */
@Component({
  selector: 'app-animal-records',
  standalone: true,
  imports: [RouterLink, AvatarComponent, HeaderBandComponent, IconComponent, OwlComponent, StatusBadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-header-band spaceId="veterinaire" [owl]="owl()">
      <div class="heros">
        <div class="texte">
          <div class="surtitre">{{ today }}</div>
          <h1 class="display">Bonjour {{ user.name }} !</h1>
          <p>{{ summary() }}</p>
        </div>
        <div class="tuile-nuit"><div class="n">{{ animals().length }}</div><div class="l">animaux suivis</div></div>
        <div class="hulotte"><app-owl [state]="owl()" [size]="52" /><div><b>{{ owlText().title }}</b><span>{{ owlText().text }}</span></div></div>
      </div>
    </app-header-band>
    <div class="page">
      <div class="colonne">
        <div class="entete"><h2 class="titre-page">Les dossiers</h2></div>
        @if (unreachable()) {
          <p class="message message-erreur">Le serveur ne répond pas. Vérifie que le backend tourne, puis recharge la page.</p>
        }
        <div class="grille">
          @for (row of rows(); track row.animal.id) {
            <a class="carte dossier" [routerLink]="['/veterinaire/animaux', row.animal.id]">
              <app-avatar [name]="row.animal.name" [size]="56" />
              <div class="corps">
                <div class="ligne"><b class="titre-carte">{{ row.animal.name }}</b><span class="espace"></span><app-status-badge [tone]="row.tone" /></div>
                <span class="petit discret">{{ row.animal.species }}, {{ row.where }}</span>
              </div>
              <app-icon name="chevron" class="fleche" />
            </a>
          }
        </div>
      </div>
    </div>
  `,
  styles: `
    .grille { display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); gap: 16px; }
    .dossier { flex-direction: row; align-items: center; gap: 16px; padding: 20px; }
    .dossier:hover { box-shadow: 0 0 0 2px var(--action-violet), var(--ombre-carte); }
    .corps { flex: 1; display: flex; flex-direction: column; gap: 4px; min-width: 0; }
    .fleche { color: var(--action-violet); }
  `,
})
export class AnimalRecordsComponent {
  private readonly api = inject(SanctuaryApi);
  private readonly auth = inject(AuthService);
  get user() { return this.auth.user()!; }
  private readonly watch = inject(Watch);
  // readonly user = SPACES.veterinaire.user;
  readonly today = longDate();
  readonly animals = signal<Animal[]>([]);
  private readonly enclosures = signal<Enclosure[]>([]);
  private readonly sensors = signal<Sensor[]>([]);
  private readonly alerts = signal<Alert[]>([]);
  readonly unreachable = signal(false);

  private readonly names = computed(() => new Names(this.enclosures(), this.animals(), this.sensors()));
  readonly owl = computed(() => owlState(this.alerts(), this.watch.telemetry()));
  readonly owlText = computed(() => owlMessage(this.alerts(), this.watch.telemetry()));
  private readonly animalAlerts = computed(() => this.alerts().filter((a) => a.subject.type === 'animal'));
  readonly summary = computed(() => {
    const count = new Set(this.animalAlerts().map((a) => a.subject.id)).size;
    return count ? `${plural(count, 'animal a', 'animaux ont')} une alerte en cours sur sa santé.` : 'Aucun animal n\'a d\'alerte sur sa santé en ce moment.';
  });
  readonly rows = computed(() =>
    this.animals().map((animal) => ({
      animal,
      tone: worstTone(this.animalAlerts().filter((a) => a.subject.id === animal.id)),
      where: animal.enclosureId ? this.names().subject('enclosure', animal.enclosureId) : 'sans enclos',
    })),
  );

  constructor() {
    // une alerte qui change ailleurs met l'écran à jour sans recharger
    this.watch.alertChanges$.pipe(takeUntilDestroyed()).subscribe(() => this.api.activeAlerts().subscribe((alerts) => this.alerts.set(alerts)));
    forkJoin({ animals: this.api.animals(), enclosures: this.api.enclosures(), sensors: this.api.sensors(), alerts: this.api.activeAlerts() }).subscribe({
      next: (data) => {
        this.animals.set(data.animals);
        this.enclosures.set(data.enclosures);
        this.sensors.set(data.sensors);
        this.alerts.set(data.alerts);
      },
      error: () => this.unreachable.set(true),
    });

    // Rafraîchissement automatique des alertes toutes les 5 secondes
    timer(5000, 5000)
      .pipe(takeUntilDestroyed())
      .subscribe(() => {
        if (!this.unreachable()) {
          this.api.activeAlerts().pipe(catchError(() => of([]))).subscribe((alerts) => this.alerts.set(alerts));
        }
      });
  }
}
