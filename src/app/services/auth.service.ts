import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../config/api.config';
import { Role } from '../models/role.model';
import { BannerService } from './banner.service';
import {
  AuthResponse,
  CompleteRegistrationRequest,
  LoginRequest,
  MessageResponse,
  RegistrationInfo,
  RegistrationStartRequest,
  User,
} from '../models/user.model';
import {
  ForgotPasswordRequest,
  PasswordHintResponse,
  ResetInfo,
  ResetPasswordRequest,
} from '../models/password.model';

const TOKEN_KEY = 'auth_token';
const USER_KEY = 'auth_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly banners = inject(BannerService);

  private readonly user = signal<User | null>(this.readStoredUser());
  private token: string | null = this.readStorage(TOKEN_KEY);

  // Signal: use currentUser() in components/templates; it updates on login/logout
  readonly currentUser = this.user.asReadonly();

  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${API_URL}/auth/login`, request)
      .pipe(tap((response) => this.saveSession(response)));
  }

  // Step 1: asks the backend to email a link to the given address
  startRegistration(request: RegistrationStartRequest): Observable<MessageResponse> {
    return this.http.post<MessageResponse>(`${API_URL}/auth/register/start`, request);
  }

  // Checks the link from the email (errors with 410 if invalid or expired)
  getRegistrationInfo(token: string): Observable<RegistrationInfo> {
    return this.http.get<RegistrationInfo>(`${API_URL}/auth/register/info`, { params: { token } });
  }

  // Step 2: creates the account
  completeRegistration(request: CompleteRegistrationRequest): Observable<User> {
    return this.http.post<User>(`${API_URL}/auth/register/complete`, request);
  }

  // ---- forgot password ----

  // Step 1: account name -> masked email on that account (e.g. *****abc@gmail.com)
  getEmailHint(accountName: string): Observable<PasswordHintResponse> {
    return this.http.post<PasswordHintResponse>(`${API_URL}/auth/password/hint`, { accountName });
  }

  // Step 2: account name + full email -> an email with the reset link (same answer whether it matched or not)
  forgotPassword(request: ForgotPasswordRequest): Observable<MessageResponse> {
    return this.http.post<MessageResponse>(`${API_URL}/auth/password/forgot`, request);
  }

  // Checks the link from the email (errors with 410 if invalid or expired)
  getResetInfo(token: string): Observable<ResetInfo> {
    return this.http.get<ResetInfo>(`${API_URL}/auth/password/reset-info`, { params: { token } });
  }

  // Step 3: sets the new password (400 if it is the same as the old one)
  resetPassword(request: ResetPasswordRequest): Observable<MessageResponse> {
    return this.http.post<MessageResponse>(`${API_URL}/auth/password/reset`, request);
  }

  // Clears the session. The caller decides where to navigate afterwards.
  logout(): void {
    this.token = null;
    this.user.set(null);
    this.removeStorage(TOKEN_KEY);
    this.removeStorage(USER_KEY);
    this.banners.reset(); // the banners the person closed come back at the next login
  }

  getToken(): string | null {
    return this.token;
  }

  // True only if there is a token that hasn't expired yet
  isAuthenticated(): boolean {
    return !!this.token && !this.isExpired(this.token);
  }

  // True if a token is stored but its time is up (so the login page can say "your session expired")
  hasExpiredToken(): boolean {
    return !!this.token && this.isExpired(this.token);
  }

  // Reloads the current person from the server: the activation status may have changed since the login
  refreshCurrentUser(): void {
    if (!this.token) {
      return;
    }
    this.http.get<User>(`${API_URL}/users/me`).subscribe({
      next: (user) => {
        this.user.set(user);
        this.writeStorage(USER_KEY, JSON.stringify(user));
      },
      error: () => {
        // A 401 is handled by the interceptor. Any other problem: keep what we have.
      },
    });
  }

  // Replaces the person we know about (for example after they changed a setting)
  setCurrentUser(user: User): void {
    this.user.set(user);
    this.writeStorage(USER_KEY, JSON.stringify(user));
  }

  hasRole(role: Role): boolean {
    return this.user()?.role === role;
  }

  hasAnyRole(roles: Role[]): boolean {
    const current = this.user()?.role;
    return !!current && roles.includes(current);
  }

  private saveSession(response: AuthResponse): void {
    this.banners.reset();
    this.token = response.token;
    this.user.set(response.user);
    this.writeStorage(TOKEN_KEY, response.token);
    this.writeStorage(USER_KEY, JSON.stringify(response.user));
  }

  // Reads the "exp" claim of the JWT (seconds since epoch). The server still validates the token.
  private isExpired(token: string): boolean {
    try {
      const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      const exp = JSON.parse(atob(payload)).exp;
      return typeof exp !== 'number' || exp * 1000 <= Date.now();
    } catch {
      return true;
    }
  }

  private readStoredUser(): User | null {
    const raw = this.readStorage(USER_KEY);
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw) as User;
    } catch {
      return null;
    }
  }

  private readStorage(key: string): string | null {
    try {
      return localStorage.getItem(key);
    } catch {
      return null;
    }
  }

  private writeStorage(key: string, value: string): void {
    try {
      localStorage.setItem(key, value);
    } catch {
      // storage unavailable: the session just won't survive a page reload
    }
  }

  private removeStorage(key: string): void {
    try {
      localStorage.removeItem(key);
    } catch {
      // ignore
    }
  }
}
