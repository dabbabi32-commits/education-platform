import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { getErrorMessage } from '../../utils/error.util';

@Component({
  selector: 'app-forgot-password',
  imports: [RouterLink],
  templateUrl: './forgot-password.component.html',
})
export class ForgotPasswordComponent {
  private readonly auth = inject(AuthService);

  protected readonly accountName = signal('');
  protected readonly maskedEmail = signal<string | null>(null);
  protected readonly email = signal('');

  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly sent = signal(false);

  // Step 1: account name -> hint of the email on the account
  protected onFindAccount(event: Event): void {
    event.preventDefault();
    const accountName = this.accountName().trim();
    if (!accountName) {
      this.error.set('Please enter your account name.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.auth.getEmailHint(accountName).subscribe({
      next: (response) => {
        this.maskedEmail.set(response.maskedEmail);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(getErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  // Step 2: the full email -> the reset link is sent
  protected onSendLink(event: Event): void {
    event.preventDefault();
    const email = this.email().trim();
    if (!/^\S+@\S+\.\S+$/.test(email)) {
      this.error.set('Please enter the full email address.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.auth.forgotPassword({ accountName: this.accountName().trim(), email }).subscribe({
      next: () => {
        this.loading.set(false);
        this.sent.set(true);
      },
      error: (err) => {
        this.error.set(getErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  // Back to step 1 (wrong account name)
  protected changeAccount(): void {
    this.maskedEmail.set(null);
    this.email.set('');
    this.error.set(null);
  }
}
