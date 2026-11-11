import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, catchError, map, of, switchMap, tap } from 'rxjs';
import type { Role } from './auth.types';

export type StaffAccount = { username: string; role: Role };

export type AuthUser = {
  id: string;
  name: string;
  role: Role;
};

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  readonly user = signal<AuthUser | null | undefined>(undefined);

  restore(): Observable<AuthUser | null> {
    return this.http.get<{ username: string; role: Role }>('/api/auth/me', { withCredentials: true }).pipe(
      map((data) => this.toUser(data)),
      tap((user) => this.user.set(user)),
      catchError(() => {
        this.user.set(null);
        return of(null);
      }),
    );
  }

  login(username: string, password: string): Observable<AuthUser> {
    return this.http.post<void>('/api/auth/login', { username, password }, { withCredentials: true }).pipe(
      switchMap(() => this.restore()),
      map((user) => {
        if (!user) throw new Error('Authentication failed');
        return user;
      }),
    );
  }

  register(username: string, password: string, role: Role): Observable<AuthUser> {
    return this.http.post('/api/auth/register', { username, password, role }, { responseType: 'text' }).pipe(
      switchMap(() => this.login(username, password)),
    );
  }

  logout(): Observable<void> {
    return this.http.post<void>('/api/auth/logout', {}, { withCredentials: true }).pipe(
      tap(() => this.user.set(null)),
    );
  }

  staff(): Observable<StaffAccount[]> {
    return this.http.get<StaffAccount[]>('/api/auth/users', { withCredentials: true });
  }

  changeRole(username: string, role: Role): Observable<void> {
    return this.http.patch(`/api/auth/users/${encodeURIComponent(username)}/role`, { role }, {
      withCredentials: true,
      responseType: 'text',
    }).pipe(map(() => undefined));
  }

  home(role: Role): string {
    return { SOIGNEUR: '/soigneur', VETERINAIRE: '/veterinaire', DIRECTION: '/direction' }[role];
  }

  private toUser(data: { username: string; role: Role }): AuthUser {
    // l'identifiant reste en minuscules et le prénom affiché prend une majuscule
    const name = data.username.charAt(0).toUpperCase() + data.username.slice(1);
    return { id: data.username, name, role: data.role };
  }
}
