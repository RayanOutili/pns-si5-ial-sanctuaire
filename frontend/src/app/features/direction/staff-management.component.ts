import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AuthService, type StaffAccount } from '../../core/auth/auth.service';
import type { Role } from '../../core/auth/auth.types';
import { AvatarComponent } from '../../shared/avatar.component';
import { HeaderBandComponent } from '../../shared/header-band.component';
import { IconComponent } from '../../shared/icon.component';

@Component({
  selector: 'app-staff-management',
  standalone: true,
  imports: [RouterLink, AvatarComponent, HeaderBandComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-header-band spaceId="direction">
      <div class="heros">
        <div class="texte">
          <div class="surtitre">Administration</div>
          <h1 class="display">L'équipe du refuge</h1>
          <p>Gère les rôles des comptes sans modifier ton propre accès.</p>
        </div>
      </div>
    </app-header-band>

    <main class="page">
      <section class="carte staff-card">
        <a class="btn btn-lien" routerLink="/direction"><app-icon name="chevron" [size]="16" class="back" /> Retour au refuge</a>
        <div>
          <h2 class="titre-page">Comptes et rôles</h2>
          <p class="discret">Les changements sont appliqués uniquement après avoir cliqué sur Enregistrer.</p>
        </div>
        @if (message(); as text) { <p class="message" [class.message-ok]="messageOk()">{{ text }}</p> }
        @for (account of staff(); track account.username) {
          <div class="account">
            <app-avatar [name]="account.username" />
            <div class="identity">
              <b>{{ account.username }}</b>
              @if (isCurrentUser(account)) { <span class="petit discret">Compte actuel</span> }
            </div>
            <select [value]="draftRole(account)" [disabled]="isCurrentUser(account) || saving() === account.username"
              (change)="selectRole(account, $any($event.target).value)">
              <option value="SOIGNEUR">Soigneur</option>
              <option value="VETERINAIRE">Vétérinaire</option>
              <option value="DIRECTION">Direction</option>
            </select>
          </div>
        } @empty {
          <p class="vide">Aucun compte enregistré.</p>
        }
        <button class="btn btn-principal" type="button" [disabled]="saving() !== null" (click)="saveAll()">
          {{ saving() ? 'Enregistrement…' : 'Enregistrer les changements' }}
          <app-icon name="chevron" [size]="16" />
        </button>
      </section>
    </main>
  `,
  styles: [`
    .staff-card { width: min(900px, 100%); margin: 0 auto; }
    .back { transform: rotate(180deg); }
    .account { display: flex; align-items: center; gap: 16px; padding: 14px 0; border-top: 1px solid var(--trait-doux); }
    .identity { display: flex; flex-direction: column; min-width: 180px; }
    .account select { margin-left: auto; border: 1px solid var(--trait-doux); border-radius: 10px; padding: 8px 10px; background: var(--fond-page); }
    @media (max-width: 700px) {
      .account { flex-wrap: wrap; }
      .account select { margin-left: 0; }
    }
  `],
})
export class StaffManagementComponent {
  private readonly auth = inject(AuthService);
  readonly staff = signal<StaffAccount[]>([]);
  readonly drafts = signal<Record<string, Role>>({});
  readonly saving = signal<string | null>(null);
  readonly message = signal<string | null>(null);
  readonly messageOk = signal(true);

  constructor() {
    this.auth.staff().subscribe({
      next: (accounts) => {
        this.staff.set(accounts);
        this.drafts.set(Object.fromEntries(accounts.map((account) => [account.username, account.role])));
      },
      error: () => this.showMessage('Les comptes ne peuvent pas être chargés.', false),
    });
  }

  isCurrentUser(account: StaffAccount): boolean {
    return this.auth.user()?.id === account.username;
  }

  draftRole(account: StaffAccount): Role {
    return this.drafts()[account.username] ?? account.role;
  }

  selectRole(account: StaffAccount, role: Role): void {
    this.drafts.update((drafts) => ({ ...drafts, [account.username]: role }));
  }

  saveAll(): void {
    const changes = this.staff().filter((account) =>
      !this.isCurrentUser(account) && this.draftRole(account) !== account.role);
    if (!changes.length) {
      this.showMessage('Aucun changement à enregistrer.', true);
      return;
    }

    this.saving.set('all');
    forkJoin(changes.map((account) => this.auth.changeRole(account.username, this.draftRole(account)))).subscribe({
      next: () => {
        this.staff.update((accounts) => accounts.map((account) => ({
          ...account,
          role: this.draftRole(account),
        })));
        this.showMessage(`${changes.length} rôle${changes.length > 1 ? 's' : ''} mis à jour.`, true);
        this.saving.set(null);
      },
      error: () => {
        this.showMessage('Les changements n’ont pas pu être enregistrés.', false);
        this.saving.set(null);
      },
    });
  }

  private showMessage(text: string, ok: boolean): void {
    this.message.set(text);
    this.messageOk.set(ok);
  }
}
