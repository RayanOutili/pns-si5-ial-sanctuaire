import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { forkJoin, interval, merge, of, timer } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { SanctuaryApi } from '../../core/api/sanctuary-api.service';
import { AuthService } from '../../core/auth/auth.service';
import { Watch } from '../../core/watch.service';
import type { Alert, Animal, Eaten, Enclosure, LatestMeasurement, MonitoringProfile, Sensor } from '../../core/api/models';
import { SPACES } from '../../core/spaces';
import {
  Names, alertTone, clock, enclosureType, formatMeasurementTime, longDate, owlMessage, owlState, plural, quantityIcon, quantityLabel, quantityUnit, worstTone,
  type IconName, type Tone,
} from '../../core/wording';
import { AlertCardComponent } from '../../shared/alert-card.component';
import { AvatarComponent } from '../../shared/avatar.component';
import { HeaderBandComponent } from '../../shared/header-band.component';
import { IconComponent } from '../../shared/icon.component';
import { OwlComponent } from '../../shared/owl.component';
import { RangeGaugeComponent } from '../../shared/range-gauge.component';
import { StatusBadgeComponent } from '../../shared/status-badge.component';

type Reading = {
  label: string;
  icon: IconName;
  tone: Tone;
  value: number | null;
  unit: string;
  min: number | null;
  max: number | null;
  // une porte s'affiche en mots plutôt que sur une jauge
  word: string | null;
  recordedAt: string | null;
};

type Entry = { at: string; title: string; text: string };

const SEVERITY: Tone[] = ['critique', 'muet', 'attention', 'en-cours', 'normal'];

/** la journée d'un soigneur avec ce qui l'attend dans ses enclos et de quoi noter ce qu'il voit */
@Component({
  selector: 'app-keeper-day',
  standalone: true,
  imports: [AlertCardComponent, AvatarComponent, HeaderBandComponent, IconComponent, OwlComponent, RangeGaugeComponent, StatusBadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './keeper-day.component.html',
  styleUrl: './keeper-day.component.css',
})
export class KeeperDayComponent {
  private readonly api = inject(SanctuaryApi);
  private readonly auth = inject(AuthService);
  get user() { return this.auth.user()!; }
  private readonly watch = inject(Watch);
  // readonly user = SPACES.soigneur.user;
  readonly today = longDate();
  readonly formatMeasurementTime = formatMeasurementTime;

  private readonly enclosures = signal<Enclosure[]>([]);
  private readonly animals = signal<Animal[]>([]);
  private readonly sensors = signal<Sensor[]>([]);
  private readonly alerts = signal<Alert[]>([]);
  private readonly profiles = signal<Record<string, MonitoringProfile | null>>({});
  private readonly latest = signal<Record<string, LatestMeasurement[]>>({});
  readonly entries = signal<Entry[] | null>([]);
  readonly loaded = signal(false);
  readonly unreachable = signal(false);
  readonly busy = signal<string | null>(null);

  readonly names = computed(() => new Names(this.enclosures(), this.animals(), this.sensors()));
  readonly mine = computed(() => this.enclosures().filter((e) => e.keepers.includes(this.user.id)));
  private readonly mineIds = computed(() => new Set(this.mine().map((e) => e.id)));
  readonly myAnimals = computed(() => this.animals().filter((a) => a.enclosureId && this.mineIds().has(a.enclosureId)));

  readonly myAlerts = computed(() =>
    this.alerts()
      .filter((a) => a.kind === 'TELEMETRY_SILENT' || this.mineIds().has(this.names().enclosureOf(a.subject.type, a.subject.id) ?? ''))
      .sort((a, b) => SEVERITY.indexOf(alertTone(a)) - SEVERITY.indexOf(alertTone(b)) || a.raisedAt.localeCompare(b.raisedAt)),
  );
  readonly owl = computed(() => owlState(this.myAlerts(), this.watch.telemetry()));
  readonly owlText = computed(() => owlMessage(this.myAlerts(), this.watch.telemetry()));
  readonly summary = computed(() => {
    const alerts = this.myAlerts();
    if (!alerts.length) return 'Rien ne t\'attend dans tes enclos pour le moment. Bonne tournée !';
    const urgent = alerts.filter((a) => alertTone(a) === 'critique').length;
    const start = `${plural(alerts.length, 'alerte t\'attend', 'alertes t\'attendent')} dans tes enclos`;
    return urgent ? `${start}, dont ${plural(urgent, 'urgente', 'urgentes')}.` : `${start}.`;
  });

  readonly cards = computed(() =>
    this.mine().map((enclosure) => {
      const alerts = this.myAlerts().filter((a) => this.names().enclosureOf(a.subject.type, a.subject.id) === enclosure.id);
      const animals = this.myAnimals().filter((a) => a.enclosureId === enclosure.id);
      const readings = this.sensors()
        .filter((s) => s.subject.type === 'enclosure' && s.subject.id === enclosure.id)
        .map((s) => this.reading('enclosure', enclosure.id, s));
      return {
        enclosure,
        meta: `${enclosureType(enclosure.type)}, ${plural(animals.length, 'animal', 'animaux')} pour ${plural(enclosure.capacity, 'place', 'places')}`,
        tone: worstTone(alerts),
        readings,
        animals: animals.map((animal) => ({ animal, weight: this.lastValue('animal', animal.id, 'weight') })),
      };
    }),
  );

  // formulaire d'observation
  readonly observedAnimal = signal<string | null>(null);
  readonly observationText = signal('');
  readonly flagged = signal(false);
  readonly observationMessage = signal<{ ok: boolean; text: string } | null>(null);
  // formulaire de repas
  readonly mealAnimal = signal<string | null>(null);
  readonly food = signal('');
  readonly grams = signal<number | null>(null);
  readonly eaten = signal<Eaten>('ALL');
  readonly mealMessage = signal<{ ok: boolean; text: string } | null>(null);
  readonly eatenChoices: { value: Eaten; label: string }[] = [
    { value: 'ALL', label: 'Tout' },
    { value: 'PARTLY', label: 'En partie' },
    { value: 'NOTHING', label: 'Rien' },
  ];

  constructor() {
    // une alerte qui change ailleurs ou les mesures qui avancent mettent l'écran à jour sans recharger
    merge(this.watch.alertChanges$, interval(30_000)).pipe(takeUntilDestroyed()).subscribe(() => this.load());
    this.load();

    // Rafraîchissement automatique des dernières mesures et des alertes toutes les 5 secondes
    timer(5000, 5000)
      .pipe(takeUntilDestroyed())
      .subscribe(() => {
        if (!this.unreachable() && this.loaded()) {
          this.api.activeAlerts().pipe(catchError(() => of([]))).subscribe((alerts) => this.alerts.set(alerts));
          const subjects = [
            ...this.mine().map((e) => ['enclosure', e.id]),
            ...this.myAnimals().map((a) => ['animal', a.id]),
          ];
          for (const [type, id] of subjects) {
            this.api.latest(type, id).pipe(catchError(() => of([]))).subscribe((l) => this.latest.update((all) => ({ ...all, [`${type}:${id}`]: l })));
          }
        }
      });
  }

  load(): void {
    forkJoin({
      enclosures: this.api.enclosures(),
      animals: this.api.animals(),
      sensors: this.api.sensors(),
      alerts: this.api.activeAlerts(),
    }).subscribe({
      next: (data) => {
        this.enclosures.set(data.enclosures);
        this.animals.set(data.animals);
        this.sensors.set(data.sensors);
        this.alerts.set(data.alerts);
        this.loaded.set(true);
        this.unreachable.set(false);
        this.loadDetails();
      },
      error: () => this.unreachable.set(true),
    });
  }

  // les plages et les dernières valeurs viennent après pour ne pas bloquer l'écran
  private loadDetails(): void {
    const subjects = [
      ...this.mine().map((e) => ['enclosure', e.id]),
      ...this.myAnimals().map((a) => ['animal', a.id]),
    ];
    for (const [type, id] of subjects) {
      this.api.profile(type, id).pipe(catchError(() => of(null))).subscribe((p) => this.profiles.update((all) => ({ ...all, [`${type}:${id}`]: p })));
      this.api.latest(type, id).pipe(catchError(() => of([]))).subscribe((l) => this.latest.update((all) => ({ ...all, [`${type}:${id}`]: l })));
    }
    if (!this.observedAnimal() && this.myAnimals().length) {
      this.observedAnimal.set(this.myAnimals()[0].id);
      this.mealAnimal.set(this.myAnimals()[0].id);
    }
    this.loadEntries();
  }

  private loadEntries(): void {
    const ids = this.mine().map((e) => e.id);
    if (!ids.length) return;
    forkJoin(ids.map((id) => forkJoin({ observations: this.api.observations(id), meals: this.api.meals(id) })))
      .pipe(
        map((all) => {
          const since = new Date();
          since.setHours(0, 0, 0, 0);
          const name = (id: string) => this.names().subject('animal', id);
          const entries: Entry[] = all.flatMap(({ observations, meals }) => [
            ...observations
              .filter((o) => o.author === this.user.id)
              .map((o) => ({ at: o.observedAt, title: `Observation sur ${name(o.animalId)}`, text: `« ${o.text} »` })),
            ...meals
              .filter((m) => m.author === this.user.id)
              .map((m) => ({ at: m.mealAt, title: `Repas de ${name(m.animalId)}`, text: `${m.quantityGrams} g de ${m.food.toLowerCase()}, ${this.eatenLabel(m.eaten)}` })),
          ]);
          return entries.filter((e) => new Date(e.at) >= since).sort((a, b) => b.at.localeCompare(a.at));
        }),
        catchError(() => of(null)),
      )
      .subscribe((entries) => this.entries.set(entries));
  }

  private reading(type: string, id: string, sensor: Sensor): Reading {
    const alert = this.myAlerts().find((a) =>
      (a.subject.type === type && a.subject.id === id && a.quantity === sensor.quantity) || (a.subject.type === 'sensor' && a.subject.id === sensor.deviceId));
    const range = this.profiles()[`${type}:${id}`]?.ranges[sensor.quantity] ?? null;
    const last = this.latest()[`${type}:${id}`]?.find((l) => l.grandeur === sensor.quantity);
    const value = last?.valeur ?? (alert?.kind === 'OUT_OF_NORMAL_RANGE' ? alert.value : null);
    const silent = alert?.kind === 'SENSOR_SILENT';
    let word: string | null = null;
    if (sensor.quantity === 'door_state') word = silent ? 'Muette' : value === null ? 'Inconnue' : value === 1 ? 'Ouverte' : 'Fermée';
    return {
      label: quantityLabel(sensor.quantity),
      icon: quantityIcon(sensor.quantity),
      tone: alert ? alertTone(alert) : 'normal',
      value,
      unit: last?.unite ?? alert?.unit ?? quantityUnit(sensor.quantity),
      min: range?.min ?? null,
      max: range?.max ?? null,
      word,
      recordedAt: last?.date ?? (alert?.kind === 'OUT_OF_NORMAL_RANGE' ? alert.raisedAt : null),
    };
  }

  private lastValue(type: string, id: string, quantity: string): string | null {
    const last = this.latest()[`${type}:${id}`]?.find((l) => l.grandeur === quantity);
    return last ? `${last.valeur.toLocaleString('fr-FR')} ${last.unite}` : null;
  }

  eatenLabel(eaten: Eaten): string {
    return { ALL: 'tout mangé', PARTLY: 'mangé en partie', NOTHING: 'rien mangé' }[eaten];
  }

  clock(iso: string): string {
    return clock(iso);
  }

  acknowledge(alert: Alert): void {
    this.act(alert, this.api.acknowledge(alert.id, this.user.id));
  }

  resolve(alert: Alert): void {
    this.act(alert, this.api.resolve(alert.id, this.user.id));
  }

  private act(alert: Alert, call: ReturnType<SanctuaryApi['acknowledge']>): void {
    this.busy.set(alert.id);
    call.subscribe({
      next: (updated) => {
        this.alerts.update((all) => (updated.status === 'RESOLVED' ? all.filter((a) => a.id !== updated.id) : all.map((a) => (a.id === updated.id ? updated : a))));
        this.busy.set(null);
      },
      error: () => {
        this.busy.set(null);
        this.load();
      },
    });
  }

  saveObservation(): void {
    const animal = this.observedAnimal();
    const text = this.observationText().trim();
    if (!animal || !text) return;
    this.api.addObservation(animal, this.user.id, text, this.flagged()).subscribe({
      next: () => {
        const who = this.names().subject('animal', animal);
        this.observationMessage.set({ ok: true, text: this.flagged() ? `C'est noté, et le vétérinaire de ${who} est prévenu.` : 'C\'est noté.' });
        this.observationText.set('');
        this.flagged.set(false);
        this.loadEntries();
      },
      error: (error: HttpErrorResponse) => this.observationMessage.set({ ok: false, text: failure(error) }),
    });
  }

  saveMeal(): void {
    const animal = this.mealAnimal();
    const grams = this.grams();
    if (!animal || !this.food().trim() || !grams) return;
    this.api.addMeal(animal, this.user.id, this.food().trim(), grams, this.eaten()).subscribe({
      next: () => {
        this.mealMessage.set({ ok: true, text: 'Le repas est enregistré.' });
        this.food.set('');
        this.grams.set(null);
        this.loadEntries();
      },
      error: (error: HttpErrorResponse) => this.mealMessage.set({ ok: false, text: failure(error) }),
    });
  }
}

// le backend renvoie ses refus en français dans le champ erreur
function failure(error: HttpErrorResponse): string {
  if (error.status === 404 && !error.error?.erreur) return 'Les soins quotidiens ne sont pas encore disponibles sur ce serveur.';
  return error.error?.erreur ?? 'Le serveur ne répond pas, réessaie dans un instant.';
}
