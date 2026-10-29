import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { API_URL } from '../config/api.config';
import { ApiError } from '../models/api-error.model';
import { AuthService } from '../services/auth.service';

// 1. Adds "Authorization: Bearer <token>" to every backend call (except login/register/password pages)
// 2. If the backend answers 401, logs out and goes to /login, passing the reason so that the login page
//    can explain it: TOKEN_EXPIRED, TOKEN_INVALID, PASSWORD_CHANGED or NO_TOKEN
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const isApiCall = req.url.startsWith(API_URL);
  const isAuthCall = req.url.startsWith(`${API_URL}/auth/`);
  const token = auth.getToken();

  const request =
    isApiCall && !isAuthCall && token
      ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : req;

  return next(request).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401 && isApiCall && !isAuthCall) {
        const body = error.error as Partial<ApiError> | null;
        auth.logout();
        router.navigate(['/login'], { queryParams: { reason: body?.code ?? 'NO_TOKEN' } });
      }
      return throwError(() => error);
    }),
  );
};
