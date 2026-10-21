import { Injectable } from '@angular/core';
import { Observable, of } from 'rxjs';
import type { FieldTask } from '../models/soigneur.models';
import { tasks } from '../mocks/soigneur.mock';

@Injectable({ providedIn: 'root' })
export class SoigneurWorkPlanService {
    // TODO: Consider changing the implementation to fetch tasks from an API endpoint instead of using mock data.
    loadTasks(): Observable<FieldTask[]> {
        return of(tasks.map((task) => ({ ...task, completed: false })));
    }

}