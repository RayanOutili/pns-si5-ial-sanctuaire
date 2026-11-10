import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { forkJoin, of, timer } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { SanctuaryApi } from '../../core/api/sanctuary-api.service';
import type { Alert, Animal, Enclosure, Sensor } from '../../core/api/models';
import { SPACES } from '../../core/spaces';
import { Names, longDate, owlMessage, owlState, plural, worstTone } from '../../core/wording';
import { AvatarComponent } from '../../shared/avatar.component';
import { HeaderBandComponent } from '../../shared/header-band.component';
import { IconComponent } from '../../shared/icon.component';
import { OwlComponent } from '../../shared/owl.component';
import { StatusBadgeComponent } from '../../shared/status-badge.component';

/** tous les animaux du refuge pour ouvrir leur dossier médical */
@Component({
  selector: 'app-animal-records',
  standalone: true,
  imports: [RouterLink, AvatarComponent, HeaderBandComponent, IconComponent, OwlComponent, StatusBadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './animal-records.component.html',
  styleUrls: ['./animal-records.component.css'],
})
export class AnimalRecordsComponent {
  private readonly api = inject(SanctuaryApi);
  private readonly destroyRef = inject(DestroyRef);
  readonly user = SPACES.veterinaire.user;
  readonly today = longDate();
  readonly animals = signal<Animal[]>([]);
  private readonly enclosures = signal<Enclosure[]>([]);
  private readonly sensors = signal<Sensor[]>([]);
  private readonly alerts = signal<Alert[]>([]);
  readonly unreachable = signal(false);

  private readonly names = computed(() => new Names(this.enclosures(), this.animals(), this.sensors()));
  readonly owl = computed(() => owlState(this.alerts()));
  readonly owlText = computed(() => owlMessage(this.alerts()));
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
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        if (!this.unreachable()) {
          this.api.activeAlerts().pipe(catchError(() => of([]))).subscribe((alerts) => this.alerts.set(alerts));
        }
      });
  }
}
