import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { AvatarComponent } from '../../shared/avatar.component';

// les comptes créés au lancement pour essayer chaque espace sans s'inscrire
const DEMO_PASSWORD = 'refuge';
const DEMO_ACCOUNTS = [
  { username: 'camille', name: 'Camille', role: 'Soigneuse' },
  { username: 'martin', name: 'Martin', role: 'Vétérinaire' },
  { username: 'claire', name: 'Claire', role: 'Directrice' },
];

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink, AvatarComponent],
  template: `
    <main class="auth-page">
      <form class="auth-card" (ngSubmit)="submit()">
        <p class="auth-kicker">Sanctuaire</p>
        <h1>Connexion</h1>
        <p class="auth-muted">Choisis un compte de démonstration pour entrer dans son espace.</p>
        <div class="demo">
          @for (account of demoAccounts; track account.username) {
            <button class="demo-compte" type="button" [disabled]="busy()" (click)="demo(account.username)">
              <app-avatar [name]="account.name" [size]="40" />
              <span><b>{{ account.name }}</b><small>{{ account.role }}</small></span>
            </button>
          }
        </div>
        <p class="separateur">ou avec un identifiant</p>
        <label>Identifiant<input name="username" [(ngModel)]="username" required autocomplete="username"></label>
        <label>Mot de passe<input name="password" [(ngModel)]="password" required type="password" autocomplete="current-password"></label>
        @if (error()) { <p class="auth-error">{{ error() }}</p> }
        <button class="btn btn-principal" type="submit" [disabled]="busy() || !username || !password">Se connecter</button>
        <a routerLink="/register">Créer un compte</a>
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
    .auth-muted { color: var(--encre-secondaire); }
    .auth-error { color: #a52b2b; }
    .demo { display: flex; flex-direction: column; gap: 10px; }
    .demo-compte { display: flex; align-items: center; gap: 14px; border: 2px solid var(--trait-doux); border-radius: 16px; background: var(--fond-carte); padding: 10px 14px; cursor: pointer; text-align: left; font: inherit; color: var(--encre-principale); }
    .demo-compte:hover:not(:disabled) { border-color: var(--action-violet); background: var(--action-violet-clair); }
    .demo-compte span { display: flex; flex-direction: column; }
    .demo-compte small { color: var(--encre-secondaire); }
    .separateur { color: var(--encre-secondaire); text-align: center; font-size: 14px; }
  `],
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  username = '';
  password = '';
  readonly error = signal('');
  readonly busy = signal(false);
  readonly demoAccounts = DEMO_ACCOUNTS;

  demo(username: string): void {
    this.username = username;
    this.password = DEMO_PASSWORD;
    this.submit();
  }

  submit(): void {
    this.busy.set(true);
    this.error.set('');
    this.auth.login(this.username, this.password).subscribe({
      next: (user) => this.router.navigateByUrl(this.auth.home(user.role)),
      error: () => { this.error.set('Identifiant ou mot de passe incorrect.'); this.busy.set(false); },
    });
  }
}
