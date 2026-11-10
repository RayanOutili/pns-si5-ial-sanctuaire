import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { SPACES, type SpaceId } from '../core/spaces';
import { AuthService } from '../core/auth/auth.service';
import type { OwlState } from '../core/wording';
import { AvatarComponent } from './avatar.component';
import { IconComponent } from './icon.component';
import { OwlComponent } from './owl.component';

/** le bandeau nuit de chaque espace avec la navigation et un bord ondulé comme sur le site de Beauval */
@Component({
  selector: 'app-header-band',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, AvatarComponent, IconComponent, OwlComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header>
      <nav>
        <a class="logo" routerLink="/"><app-owl [state]="owl()" [size]="40" />Sanctuaire</a>
        <div class="liens">
          @for (link of space().links; track link.path) {
            <a [routerLink]="link.path" routerLinkActive="actif" [routerLinkActiveOptions]="{ exact: false }">{{ link.label }}</a>
          }
        </div>
        <span class="espace"></span>
        <span class="role">{{ space().label }}</span>
        @if (auth.user(); as user) {
          <span class="user">{{ user.name }}</span>
          <button class="logout" type="button" (click)="logout()">Déconnexion</button>
          <app-avatar [name]="user.name" [size]="38" [night]="true" />
        }
      </nav>
      <ng-content />
    </header>
    <svg class="vague" viewBox="0 0 1440 44" preserveAspectRatio="none" aria-hidden="true">
      <path d="M0 0H1440V20C1330 44 1215 6 1090 24C965 42 860 8 735 24C610 40 500 6 375 22C250 38 130 6 0 28Z" />
    </svg>
  `,
  styles: `
    :host { display: block; }
    header { background: var(--nuit-profonde); color: var(--fond-carte); padding: 20px 48px 24px; display: flex; flex-direction: column; gap: 40px; }
    nav { display: flex; align-items: center; gap: 28px; }
    .logo { display: flex; align-items: center; gap: 10px; font-family: var(--police-titre); font-size: 28px; }
    .liens { display: flex; gap: 28px; padding-left: 16px; }
    .liens a { color: var(--nuit-texte); font-weight: 700; padding-bottom: 6px; border-bottom: 3px solid transparent; }
    .liens a.actif { color: var(--fond-carte); border-color: var(--accent-or); }
    .role { background: var(--nuit-claire); border-radius: 999px; padding: 8px 16px; font-weight: 700; }
    .user { color: var(--nuit-texte); font-weight: 700; }
    .logout { border: 0; background: none; color: var(--nuit-texte); cursor: pointer; font-weight: 700; }
    .vague { display: block; width: 100%; height: 44px; fill: var(--nuit-profonde); }
  `,
})
export class HeaderBandComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  readonly spaceId = input.required<SpaceId>();
  readonly owl = input<OwlState>('veille');
  readonly space = computed(() => SPACES[this.spaceId()]);
  logout(): void {
    this.auth.logout().subscribe(() => this.router.navigateByUrl('/login'));
  }

}
