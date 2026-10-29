import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { getErrorMessage } from '../../utils/error.util';
import { PasswordFieldComponent } from '../password-field/password-field.component';

@Component({
  selector: 'app-reset-password',
  imports: [PasswordFieldComponent, RouterLink],
  templateUrl: './reset-password.component.html',
})
export class ResetPasswordComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  private token = '';

  protected readonly checking = signal(true);
  protected readonly linkError = signal<string | null>(null);
  protected readonly accountName = signal<string | null>(null);

  protected readonly password = signal('');
  protected readonly confirmPassword = signal('');

  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.token = this.route.snapshot.queryParamMap.get('token') ?? '';
    if (!this.token) {
      this.checking.set(false);
      this.linkError.set('This link is incomplete. Please use the link from your email.');
      return;
    }

    // Check the link before showing the form
    this.auth.getResetInfo(this.token).subscribe({
      next: (info) => {
        this.accountName.set(info.accountName);
        this.checking.set(false);
      },
      error: (err) => {
        this.linkError.set(getErrorMessage(err));
        this.checking.set(false);
      },
    });
  }

  protected onSubmit(event: Event): void {
    event.preventDefault();

    if (!this.password()) {
      this.error.set('Please choose a new password.');
      return;
    }
    if (this.password() !== this.confirmPassword()) {
      this.error.set('The two passwords do not match.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.auth.resetPassword({ token: this.token, newPassword: this.password() }).subscribe({
      next: () => this.router.navigate(['/login'], { queryParams: { reset: 'true' } }),
      error: (err) => {
        // For example "The new password cannot be the same as your old password"
        this.loading.set(false);
        this.error.set(getErrorMessage(err));
      },
    });
  }
}
