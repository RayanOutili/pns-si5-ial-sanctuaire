import { Injectable, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { Observable, of, timer } from 'rxjs';
import { catchError, debounceTime, share, switchMap } from 'rxjs/operators';
import { SanctuaryApi } from './api/sanctuary-api.service';

/** ce qui change sans que personne ne clique avec les alertes en direct et le battement de la télémétrie */
@Injectable({ providedIn: 'root' })
export class Watch {
  private readonly api = inject(SanctuaryApi);

  readonly telemetry = toSignal(
    timer(0, 15_000).pipe(switchMap(() => this.api.telemetryState().pipe(catchError(() => of(null))))),
    { initialValue: null },
  );

  // le navigateur rouvre seul le flux s'il se coupe donc rien à gérer de plus ici
  readonly alertChanges$ = new Observable<void>((subscriber) => {
    const source = new EventSource('/api/alertes/flux');
    const notify = () => subscriber.next();
    source.addEventListener('alerte', notify);
    return () => source.close();
  }).pipe(debounceTime(300), share());
}
