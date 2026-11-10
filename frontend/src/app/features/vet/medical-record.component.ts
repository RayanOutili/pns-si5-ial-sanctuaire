import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin, of, timer } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { SanctuaryApi } from '../../core/api/sanctuary-api.service';
import { AuthService } from '../../core/auth/auth.service';
import { Watch } from '../../core/watch.service';
import type { Alert, Animal, Enclosure, JournalEntry, MedicalRecord, MonitoringProfile, Sensor, SeriesPoint, Treatment } from '../../core/api/models';
import { SPACES } from '../../core/spaces';
import { Names, alertTone, clock, owlState, personName, type IconName, type Tone } from '../../core/wording';
import { AlertCardComponent } from '../../shared/alert-card.component';
import { AvatarComponent } from '../../shared/avatar.component';
import { HeaderBandComponent } from '../../shared/header-band.component';
import { IconComponent } from '../../shared/icon.component';
import { StatusBadgeComponent } from '../../shared/status-badge.component';
import { WeightChartComponent } from '../../shared/weight-chart.component';

const JOURNAL: Record<JournalEntry['action'], { title: string; icon: IconName; tone: Tone }> = {
  CONSULTATION_ADDED: { title: 'Consultation', icon: 'dossier', tone: 'en-cours' },
  TREATMENT_STARTED: { title: 'Traitement commencé', icon: 'stethoscope', tone: 'en-cours' },
  TREATMENT_CLOSED: { title: 'Traitement clôturé', icon: 'valider', tone: 'normal' },
  OBSERVATION_ATTACHED: { title: 'Observation signalée', icon: 'alerte', tone: 'attention' },
};

type Form = 'consultation' | 'traitement' | 'seuils' | null;

/** le dossier médical d'un animal avec son poids sa surveillance et son journal */
@Component({
  selector: 'app-medical-record',
  standalone: true,
  imports: [RouterLink, AlertCardComponent, AvatarComponent, HeaderBandComponent, IconComponent, StatusBadgeComponent, WeightChartComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './medical-record.component.html',
  styleUrl: './medical-record.component.css',
})
export class MedicalRecordComponent {
  private readonly api = inject(SanctuaryApi);
  private readonly watch = inject(Watch);
  // readonly user = SPACES.veterinaire.user;
  private readonly auth = inject(AuthService);
  get user() { return this.auth.user()!; }
  readonly animalId = signal('');

  readonly animal = signal<Animal | null>(null);
  private readonly animals = signal<Animal[]>([]);
  private readonly enclosures = signal<Enclosure[]>([]);
  private readonly sensors = signal<Sensor[]>([]);
  private readonly alerts = signal<Alert[]>([]);
  readonly profile = signal<MonitoringProfile | null>(null);
  // null veut dire que la route n'existe pas encore sur ce serveur
  readonly record = signal<MedicalRecord | null | undefined>(undefined);
  readonly weights = signal<SeriesPoint[] | null | undefined>(undefined);
  readonly temperatures = signal<SeriesPoint[] | null | undefined>(undefined);
  readonly days = signal<number>(30);
  readonly viewMode = signal<'chart' | 'table'>('chart');
  readonly notFound = signal(false);
  readonly form = signal<Form>(null);
  readonly message = signal<{ ok: boolean; text: string } | null>(null);

  // champs des formulaires
  readonly diagnosis = signal('');
  readonly notes = signal('');
  readonly treatmentName = signal('');
  readonly dosage = signal('');
  readonly plannedEnd = signal('');
  readonly rangeMin = signal<number | null>(null);
  readonly rangeMax = signal<number | null>(null);
  readonly rangeTolerance = signal<number | null>(null);

  readonly names = computed(() => new Names(this.enclosures(), this.animals(), this.sensors()));
  readonly myAlerts = computed(() => this.alerts().filter((a) => a.subject.type === 'animal' && a.subject.id === this.animalId()));
  readonly owl = computed(() => owlState(this.alerts(), this.watch.telemetry()));
  readonly weightRange = computed(() => this.profile()?.ranges['weight'] ?? null);
  // la courbe de température n'a de sens que si l'animal porte une puce thermique
  readonly hasThermometer = computed(() =>
    this.sensors().some((s) => s.quantity === 'body_temperature' && s.subject.type === 'animal' && s.subject.id === this.animalId()));
  readonly temperatureRange = computed(() => this.profile()?.ranges['body_temperature'] ?? null);
  readonly lastTemperature = computed(() => {
    const points = this.temperatures();
    return points?.length ? Math.round(points[points.length - 1].moyenne * 10) / 10 : null;
  });
  readonly lastWeight = computed(() => {
    const points = this.weights();
    return points?.length ? points[points.length - 1].moyenne : null;
  });
  readonly identity = computed(() => {
    const a = this.animal();
    if (!a) return '';
    const sex = a.sex === 'FEMALE' ? 'femelle' : a.sex === 'MALE' ? 'mâle' : 'sexe inconnu';
    const age = a.birthDate ? `, ${years(a.birthDate)} ans` : '';
    const since = new Date(a.arrivalDate).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' });
    const where = a.enclosureId ? `, à l'enclos ${this.names().subject('enclosure', a.enclosureId)}` : '';
    return `${a.species}, ${sex}${age}, au refuge depuis le ${since}${where}.`;
  });
  readonly journal = computed(() =>
    [...(this.record()?.journal ?? [])].sort((a, b) => b.at.localeCompare(a.at)).map((entry) => ({ entry, ...JOURNAL[entry.action] })),
  );

  constructor() {
    // une alerte qui change ailleurs met l'écran à jour sans recharger
    this.watch.alertChanges$.pipe(takeUntilDestroyed()).subscribe(() => this.api.activeAlerts().subscribe((alerts) => this.alerts.set(alerts)));
    inject(ActivatedRoute).paramMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      this.animalId.set(params.get('animalId') ?? '');
      this.load();
    });

    // Rafraîchissement automatique des mesures et des alertes toutes les 5 secondes
    timer(5000, 5000)
      .pipe(takeUntilDestroyed())
      .subscribe(() => {
        const id = this.animalId();
        if (id && !this.notFound()) {
          this.loadSeries(this.days());
          this.api.activeAlerts().pipe(catchError(() => of([]))).subscribe((alerts) => this.alerts.set(alerts));
        }
      });
  }

  load(): void {
    const id = this.animalId();
    forkJoin({
      animal: this.api.animal(id),
      animals: this.api.animals(),
      enclosures: this.api.enclosures(),
      sensors: this.api.sensors(),
      alerts: this.api.activeAlerts(),
    }).subscribe({
      next: (data) => {
        this.animal.set(data.animal);
        this.animals.set(data.animals);
        this.enclosures.set(data.enclosures);
        this.sensors.set(data.sensors);
        this.alerts.set(data.alerts);
      },
      error: () => this.notFound.set(true),
    });
    this.api.profile('animal', id).pipe(catchError(() => of(null))).subscribe((p) => this.profile.set(p));
    this.api.medicalRecord(id).pipe(catchError(() => of(null))).subscribe((r) => this.record.set(r));
    this.loadSeries(this.days());
    this.api.series('animal', id, 'body_temperature', 1, 'heure').pipe(catchError(() => of(null))).subscribe((t) => this.temperatures.set(t));
  }

  loadSeries(days: number): void {
    this.days.set(days);
    const id = this.animalId();
    if (!id) return;
    this.api.series('animal', id, 'weight', days).pipe(catchError(() => of(null))).subscribe((w) => this.weights.set(w));
  }

  clock(iso: string): string {
    return clock(iso);
  }

  day(iso: string): string {
    return new Date(iso).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' });
  }

  person(id: string): string {
    return personName(id);
  }

  tone(alert: Alert): Tone {
    return alertTone(alert);
  }

  // jour courant d'un traitement sur sa durée prévue
  progress(t: Treatment): { day: number; total: number; percent: number } {
    const start = new Date(t.startDate).getTime();
    const end = new Date(t.plannedEndDate).getTime();
    const total = Math.max(1, Math.round((end - start) / 86400000) + 1);
    const day = Math.min(total, Math.max(1, Math.round((Date.now() - start) / 86400000) + 1));
    return { day, total, percent: (day / total) * 100 };
  }

  open(form: Form): void {
    this.message.set(null);
    if (form === 'seuils') {
      const range = this.weightRange();
      this.rangeMin.set(range?.min ?? null);
      this.rangeMax.set(range?.max ?? null);
      this.rangeTolerance.set(range?.tolerance ?? 0);
    }
    this.form.set(this.form() === form ? null : form);
  }

  saveConsultation(): void {
    if (!this.diagnosis().trim()) return;
    this.api.addConsultation(this.animalId(), this.user.id, this.diagnosis().trim(), this.notes().trim()).subscribe({
      next: () => this.done('La consultation est ajoutée au dossier.', () => { this.diagnosis.set(''); this.notes.set(''); }),
      error: (e: HttpErrorResponse) => this.message.set({ ok: false, text: failure(e) }),
    });
  }

  saveTreatment(): void {
    if (!this.treatmentName().trim() || !this.dosage().trim() || !this.plannedEnd()) return;
    this.api.addTreatment(this.animalId(), this.user.id, this.treatmentName().trim(), this.dosage().trim(), this.plannedEnd()).subscribe({
      next: () => this.done('Le traitement commence aujourd\'hui.', () => { this.treatmentName.set(''); this.dosage.set(''); this.plannedEnd.set(''); }),
      error: (e: HttpErrorResponse) => this.message.set({ ok: false, text: failure(e) }),
    });
  }

  closeTreatment(t: Treatment): void {
    this.api.closeTreatment(this.animalId(), t.id, this.user.id).subscribe({
      next: () => this.done(`Le traitement ${t.name} est clôturé.`, () => {}),
      error: (e: HttpErrorResponse) => this.message.set({ ok: false, text: failure(e) }),
    });
  }

  saveRange(): void {
    const min = this.rangeMin();
    const max = this.rangeMax();
    if (min === null || max === null) return;
    const range = { min, max, tolerance: this.rangeTolerance() ?? 0, minDurationSeconds: this.weightRange()?.minDurationSeconds ?? 0 };
    this.api.defineRange('animal', this.animalId(), 'weight', range).subscribe({
      next: (profile) => { this.profile.set(profile); this.form.set(null); },
      error: (e: HttpErrorResponse) => this.message.set({ ok: false, text: failure(e) }),
    });
  }

  acknowledge(alert: Alert): void {
    this.api.acknowledge(alert.id, this.user.id).subscribe(() => this.load());
  }

  resolve(alert: Alert): void {
    this.api.resolve(alert.id, this.user.id).subscribe(() => this.load());
  }

  private done(text: string, reset: () => void): void {
    reset();
    this.form.set(null);
    this.message.set({ ok: true, text });
    this.api.medicalRecord(this.animalId()).pipe(catchError(() => of(null))).subscribe((r) => this.record.set(r));
  }
}

function years(birthDate: string): number {
  const birth = new Date(birthDate);
  const now = new Date();
  const before = now.getMonth() < birth.getMonth() || (now.getMonth() === birth.getMonth() && now.getDate() < birth.getDate());
  return now.getFullYear() - birth.getFullYear() - (before ? 1 : 0);
}

function failure(error: HttpErrorResponse): string {
  if (error.status === 404 && !error.error?.erreur) return 'Le dossier médical n\'est pas encore disponible sur ce serveur.';
  return error.error?.erreur ?? 'Le serveur ne répond pas, réessaie dans un instant.';
}
