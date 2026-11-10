import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, interval, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { SanctuaryApi } from '../../core/api/sanctuary-api.service';
import { Watch } from '../../core/watch.service';
import type { Alert, Animal, Enclosure, LatestMeasurement, Sensor } from '../../core/api/models';
import {
  Names, ago, alertIcon, alertTitle, alertTone, enclosureType, longDate, owlMessage, owlState, personName, plural,
  quantityIcon, quantityLabel, since, worstTone, type IconName, type Tone,
} from '../../core/wording';
import { AvatarComponent } from '../../shared/avatar.component';
import { HeaderBandComponent } from '../../shared/header-band.component';
import { IconComponent } from '../../shared/icon.component';
import { OwlComponent } from '../../shared/owl.component';
import { StatusBadgeComponent } from '../../shared/status-badge.component';

function coordinate(value: number, positive: string, negative: string): string {
  return `${Math.abs(value).toLocaleString('fr-FR', { maximumFractionDigits: 5 })}° ${value >= 0 ? positive : negative}`;
}

const TONES: Tone[] = ['critique', 'muet', 'attention', 'en-cours', 'normal'];

/** le refuge en un coup d'œil pour la direction avec les enclos les alertes l'équipe et les capteurs */
@Component({
  selector: 'app-sanctuary-overview',
  standalone: true,
  imports: [RouterLink, AvatarComponent, HeaderBandComponent, IconComponent, OwlComponent, StatusBadgeComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './sanctuary-overview.component.html',
  styleUrl: './sanctuary-overview.component.css',
})
export class SanctuaryOverviewComponent {
  private readonly api = inject(SanctuaryApi);
  private readonly watch = inject(Watch);
  readonly today = longDate();
  private readonly enclosures = signal<Enclosure[]>([]);
  private readonly animals = signal<Animal[]>([]);
  private readonly sensors = signal<Sensor[]>([]);
  readonly alerts = signal<Alert[]>([]);
  private readonly latest = signal<Record<string, LatestMeasurement[]>>({});
  readonly unreachable = signal(false);

  readonly names = computed(() => new Names(this.enclosures(), this.animals(), this.sensors()));
  readonly owl = computed(() => owlState(this.alerts(), this.watch.telemetry()));
  readonly owlText = computed(() => owlMessage(this.alerts(), this.watch.telemetry()));
  readonly places = computed(() => this.enclosures().reduce((total, e) => total + e.capacity, 0));
  readonly animalsCount = computed(() => this.enclosures().reduce((total, e) => total + e.animals.length, 0));

  readonly summary = computed(() => {
    const alerts = this.alerts();
    if (!alerts.length) return 'Aucune alerte ouverte. Tous les enclos vont bien.';
    const urgent = alerts.filter((a) => alertTone(a) === 'critique').length;
    const quiet = this.enclosures().filter((e) => !this.alertsOf(e.id).length).length;
    const start = urgent ? `${plural(urgent, 'alerte urgente', 'alertes urgentes')} et ${alerts.length - urgent} autre${alerts.length - urgent > 1 ? 's' : ''} en cours.` : `${plural(alerts.length, 'alerte', 'alertes')} en cours.`;
    return `${start} ${plural(quiet, 'enclos va', 'enclos vont')} bien.`;
  });

  readonly tiles = computed(() =>
    this.enclosures().map((enclosure) => {
      const alerts = this.alertsOf(enclosure.id);
      const tone = worstTone(alerts);
      const sensors = this.sensors().filter((s) => this.names().enclosureOf(s.subject.type, s.subject.id) === enclosure.id);
      return {
        enclosure,
        tone,
        label: enclosure.animals.length ? undefined : 'Vide',
        meta: `${enclosureType(enclosure.type)}, ${plural(enclosure.animals.length, 'animal', 'animaux')} pour ${plural(enclosure.capacity, 'place', 'places')}`,
        fill: enclosure.capacity ? (enclosure.animals.length / enclosure.capacity) * 100 : 0,
        sensors: this.byLabel(sensors),
      };
    }),
  );

  readonly openAlerts = computed(() =>
    [...this.alerts()]
      .sort((a, b) => a.raisedAt.localeCompare(b.raisedAt))
      .map((a) => ({
        alert: a,
        tone: alertTone(a),
        icon: alertIcon(a),
        title: alertTitle(a),
        where: this.names().subject(a.subject.type, a.subject.id),
        who: a.status === 'ACKNOWLEDGED' ? `${personName(a.acknowledgedBy)} s'en occupe` : 'Personne ne s\'en occupe encore',
        age: ago(a.raisedAt),
      })),
  );

  // l'équipe se déduit des affectations des enclos dans le registre
  readonly team = computed(() => {
    const byKeeper = new Map<string, string[]>();
    for (const e of this.enclosures()) for (const k of e.keepers) byKeeper.set(k, [...(byKeeper.get(k) ?? []), e.name]);
    return [...byKeeper].map(([id, names]) => ({ name: personName(id), enclosures: names.join(' et ') }));
  });

  // où sont les animaux d'après leur balise et leur collier GPS
  readonly whereabouts = computed(() =>
    this.animals()
      .filter((animal) => this.sensors().some((s) => s.subject.type === 'animal' && s.subject.id === animal.id && ['presence', 'latitude'].includes(s.quantity)))
      .map((animal) => {
        const latest = this.latest()[animal.id] ?? [];
        const find = (quantity: string) => latest.find((l) => l.grandeur === quantity);
        const presence = find('presence');
        const lat = find('latitude');
        const lon = find('longitude');
        const absent = this.alerts().some((a) => a.subject.type === 'animal' && a.subject.id === animal.id && a.quantity === 'presence');
        const tone: Tone = absent ? 'critique' : !presence ? 'muet' : presence.valeur === 1 ? 'normal' : 'attention';
        return {
          animal,
          enclosure: animal.enclosureId ? this.names().subject('enclosure', animal.enclosureId) : 'Sans enclos',
          tone,
          presence: !presence ? 'Pas encore captée' : presence.valeur === 1 ? 'Dans son enclos' : `Plus captée, ${since(presence.date)}`,
          position: lat && lon ? `${coordinate(lat.valeur, 'N', 'S')}, ${coordinate(lon.valeur, 'E', 'O')}` : null,
          positionAge: lat ? since(lat.date) : null,
          map: lat && lon ? `https://www.openstreetmap.org/?mlat=${lat.valeur}&mlon=${lon.valeur}#map=19/${lat.valeur}/${lon.valeur}` : null,
        };
      }),
  );

  readonly sensorRows = computed(() =>
    this.sensors().map((s) => {
      const tone = this.sensorTone(s);
      return {
        sensor: s,
        quantity: quantityLabel(s.quantity),
        where: this.names().subject(s.subject.type, s.subject.id),
        tone,
        state: tone === 'muet' ? 'Muet' : tone === 'normal' ? 'Rien à signaler' : 'Alerte en cours',
      };
    }),
  );

  constructor() {
    // une alerte qui change ailleurs met l'écran à jour sans recharger
    this.watch.alertChanges$.pipe(takeUntilDestroyed()).subscribe(() => {
      this.api.activeAlerts().subscribe((alerts) => this.alerts.set(alerts));
      this.loadLatest();
    });
    // le collier envoie un point toutes les 30 s donc on suit le même rythme
    interval(30_000).pipe(takeUntilDestroyed()).subscribe(() => this.loadLatest());
    forkJoin({ enclosures: this.api.enclosures(), animals: this.api.animals(), sensors: this.api.sensors(), alerts: this.api.activeAlerts() }).subscribe({
      next: (data) => {
        this.enclosures.set(data.enclosures);
        this.animals.set(data.animals);
        this.sensors.set(data.sensors);
        this.alerts.set(data.alerts);
      },
      error: () => this.unreachable.set(true),
    });
  }

  private loadLatest(): void {
    for (const animal of this.animals()) {
      this.api.latest('animal', animal.id).pipe(catchError(() => of([]))).subscribe((l) => this.latest.update((all) => ({ ...all, [animal.id]: l })));
    }
  }

  // un seul repère par grandeur dans une tuile avec l'état le plus grave de ses capteurs
  private byLabel(sensors: Sensor[]): { id: string; icon: IconName; label: string; tone: Tone }[] {
    const marks = new Map<string, { id: string; icon: IconName; label: string; tone: Tone }>();
    for (const s of sensors) {
      const label = quantityLabel(s.quantity);
      const tone = this.sensorTone(s);
      const known = marks.get(label);
      if (!known || TONES.indexOf(tone) < TONES.indexOf(known.tone)) marks.set(label, { id: s.deviceId, icon: quantityIcon(s.quantity), label, tone });
    }
    return [...marks.values()];
  }

  private alertsOf(enclosureId: string): Alert[] {
    return this.alerts().filter((a) => this.names().enclosureOf(a.subject.type, a.subject.id) === enclosureId);
  }

  // un capteur est muet s'il a son alerte de silence et en alerte si sa mesure est hors plage
  private sensorTone(s: Sensor): Tone {
    const alerts = this.alerts().filter(
      (a) => (a.subject.type === 'sensor' && a.subject.id === s.deviceId) || (a.subject.type === s.subject.type && a.subject.id === s.subject.id && a.quantity === s.quantity),
    );
    return worstTone(alerts);
  }
}
