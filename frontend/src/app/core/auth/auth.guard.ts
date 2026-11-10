import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from './auth.service';
import type { Role } from './auth.types';
import type { AuthUser } from './auth.service';

export const authGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const requiredRole = route.data['role'] as Role | undefined;
  const check = (user: AuthUser | null) => {
    if (!user) return router.createUrlTree(['/login']);
    if (requiredRole && user.role !== requiredRole) return router.createUrlTree([auth.home(user.role)]);
    return true;
  };

  const user = auth.user();
  return user !== undefined ? check(user) : auth.restore().pipe(map(check));
};
