import { inject } from '@angular/core';
import { CanActivateFn, Router, UrlTree } from '@angular/router';
import { Role } from '../models/role.model';
import { AuthService } from '../services/auth.service';

// Sends the visitor to /login. If a token was stored but its time is up, the login page says so.
function toLogin(auth: AuthService, router: Router): UrlTree {
  const expired = auth.hasExpiredToken();
  if (expired) {
    auth.logout();
  }
  return router.createUrlTree(['/login'], expired ? { queryParams: { reason: 'TOKEN_EXPIRED' } } : {});
}

// Any logged-in user
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.isAuthenticated() ? true : toLogin(auth, router);
};

// Logged in AND one of the given roles. Example in routes:
//   { path: 'admin', canActivate: [roleGuard('ADMIN')], component: ... }
// This only hides pages. The backend is what really enforces permissions.
export const roleGuard =
  (...roles: Role[]): CanActivateFn =>
  () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.isAuthenticated()) {
      return toLogin(auth, router);
    }
    return auth.hasAnyRole(roles) ? true : router.createUrlTree(['/']);
  };
