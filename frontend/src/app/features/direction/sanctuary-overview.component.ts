import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin } from 'rxjs';
import { SanctuaryApi } from '../../core/api/sanctuary-api.service';
import { Watch } from '../../core/watch.service';
import type { Alert, Animal, Enclosure, Sensor } from '../../core/api/models';
import {
  Names, ago, alertIcon, alertTitle, alertTone, enclosureType, longDate, owlMessage, owlState, personName, plural,
  quantityIcon, quantityLabel, worstTone, type Tone,
} from '../../core/wording';
import { AvatarComponent } from '../../shared/avatar.component';
import { HeaderBandComponent } from '../../shared/header-band.component';
import { IconComponent } from '../../shared/icon.component';
import { OwlComponent } from '../../shared/owl.component';
import { StatusBadgeComponent } from '../../shared/status-badge.component';

/** le refuge en un coup d'œil pour la direction avec les enclos les alertes l'équipe et les capteurs */
@Component({
  selector: 'app-sanctuary-overview',
  standalone: true,
  imports: [AvatarComponent, HeaderBandComponent, IconComponent, OwlComponent, StatusBadgeComponent],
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
        sensors: sensors.map((s) => ({ id: s.deviceId, icon: quantityIcon(s.quantity), label: quantityLabel(s.quantity), tone: this.sensorTone(s) })),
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
    this.watch.alertChanges$.pipe(takeUntilDestroyed()).subscribe(() => this.api.activeAlerts().subscribe((alerts) => this.alerts.set(alerts)));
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
