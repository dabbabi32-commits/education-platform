import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { getErrorMessage } from '../../utils/error.util';
import { PasswordFieldComponent } from '../password-field/password-field.component';

interface Notice {
  type: 'success' | 'info';
  text: string;
}

@Component({
  selector: 'app-login',
  imports: [PasswordFieldComponent, RouterLink],
  templateUrl: './login.component.html',
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly accountName = signal('');
  protected readonly password = signal('');
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  // A message set by another page through the URL (account created, password changed, session ended...)
  protected readonly notice: Notice | null = this.buildNotice();

  protected onSubmit(event: Event): void {
    event.preventDefault();
    const accountName = this.accountName().trim();

    if (!accountName || !this.password()) {
      this.error.set('Please enter your account name and password.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.auth.login({ accountName, password: this.password() }).subscribe({
      next: () => this.router.navigateByUrl(this.afterLoginUrl()),
      error: (err) => {
        this.loading.set(false);
        this.error.set(getErrorMessage(err));
      },
    });
  }

  // Where to go after the login: the page that asked for it (for example /pair?code=...), or the home page
  private afterLoginUrl(): string {
    const target = this.route.snapshot.queryParamMap.get('returnUrl');
    return target && target.startsWith('/') && !target.startsWith('//') ? target : '/home';
  }

  private buildNotice(): Notice | null {
    const params = this.route.snapshot.queryParamMap;
    if (params.get('registered') === 'true') {
      return { type: 'success', text: 'Your account is ready. You can log in now.' };
    }
    if (params.get('reset') === 'true') {
      return { type: 'success', text: 'Your password was changed. You can log in now.' };
    }
    switch (params.get('reason')) {
      case 'TOKEN_EXPIRED':
        return { type: 'info', text: 'Your session has expired. Please log in again.' };
      case 'PASSWORD_CHANGED':
        return { type: 'info', text: 'Your password was changed, so you were signed out. Please log in again.' };
      case 'TOKEN_INVALID':
        return { type: 'info', text: 'Your session is no longer valid. Please log in again.' };
      default:
        return null;
    }
  }
}
