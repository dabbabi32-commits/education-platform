import { inject } from '@angular/core';
import { CanActivateFn, Router, UrlTree } from '@angular/router';
import { Role } from '../models/role.model';
import { AuthService } from '../services/auth.service';

// Sends the visitor to /login. If a token was stored but its time is up, the login page says so.
// returnUrl brings the person back to the page they wanted (for example /pair?code=... from a QR code).
function toLogin(auth: AuthService, router: Router, returnUrl: string): UrlTree {
  const expired = auth.hasExpiredToken();
  if (expired) {
    auth.logout();
  }
  const queryParams: Record<string, string> = {};
  if (expired) {
    queryParams['reason'] = 'TOKEN_EXPIRED';
  }
  const worthRemembering = returnUrl && returnUrl !== '/' && !returnUrl.startsWith('/home') && !returnUrl.startsWith('/login');
  if (worthRemembering) {
    queryParams['returnUrl'] = returnUrl;
  }
  return router.createUrlTree(['/login'], { queryParams });
}

// Any logged-in user
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.isAuthenticated() ? true : toLogin(auth, router, state.url);
};

// Logged in AND one of the given roles. Example in routes:
//   { path: 'admin', canActivate: [roleGuard('ADMIN')], component: ... }
// This only hides pages. The backend is what really enforces permissions.
export const roleGuard =
  (...roles: Role[]): CanActivateFn =>
  (_route, state) => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.isAuthenticated()) {
      return toLogin(auth, router, state.url);
    }
    return auth.hasAnyRole(roles) ? true : router.createUrlTree(['/']);
  };
