import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import type { Role } from '../../core/auth/auth.types';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <main class="auth-page">
      <form class="auth-card" (ngSubmit)="submit()">
        <p class="auth-kicker">Sanctuaire</p>
        <h1>Créer un compte</h1>
        <label>Identifiant<input name="username" [(ngModel)]="username" required autocomplete="username"></label>
        <label>Mot de passe<input name="password" [(ngModel)]="password" required type="password" minlength="6" autocomplete="new-password"></label>
        <label>Rôle
          <select name="role" [(ngModel)]="role">
            <option value="SOIGNEUR">Soigneur</option>
            <option value="VETERINAIRE">Vétérinaire</option>
            <option value="DIRECTION">Direction</option>
          </select>
        </label>
        @if (error()) { <p class="auth-error">{{ error() }}</p> }
        <button class="btn btn-principal" type="submit" [disabled]="busy() || !username || !password">Créer le compte</button>
        <a routerLink="/login">J'ai déjà un compte</a>
      </form>
    </main>
  `,
  styles: [`
    .auth-page { min-height: 100vh; display: grid; place-items: center; padding: 24px; background: var(--fond-page); }
    .auth-card { width: min(420px, 100%); background: var(--fond-carte); border-radius: 24px; padding: 36px; box-shadow: var(--ombre-carte); display: flex; flex-direction: column; gap: 18px; }
    h1 { font-family: var(--police-titre); font-size: 46px; font-weight: 400; }
    label { display: flex; flex-direction: column; gap: 6px; font-weight: 700; }
    input, select { border: 0; border-radius: 12px; background: var(--fond-page); padding: 12px 14px; outline: none; }
    a { color: var(--action-violet); font-weight: 700; }
    .auth-kicker { color: var(--action-violet); font-weight: 800; text-transform: uppercase; letter-spacing: .08em; }
    .auth-error { color: #a52b2b; }
  `],
})
export class RegisterComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  username = '';
  password = '';
  role: Role = 'SOIGNEUR';
  readonly error = signal('');
  readonly busy = signal(false);

  submit(): void {
    this.busy.set(true);
    this.error.set('');
    this.auth.register(this.username, this.password, this.role).subscribe({
      next: (user) => this.router.navigateByUrl(this.auth.home(user.role)),
      error: (error) => { this.error.set(error.status === 400 ? 'Cet identifiant est déjà utilisé.' : 'Impossible de créer le compte.'); this.busy.set(false); },
    });
  }
}
