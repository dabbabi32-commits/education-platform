import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Role } from '../../models/role.model';
import { AuthService } from '../../services/auth.service';
import { getErrorMessage } from '../../utils/error.util';

@Component({
  selector: 'app-register-request',
  imports: [RouterLink],
  templateUrl: './register-request.component.html',
})
export class RegisterRequestComponent {
  private readonly auth = inject(AuthService);

  protected readonly name = signal('');
  protected readonly email = signal('');
  protected readonly role = signal<Role>('STUDENT');

  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly sent = signal(false);

  protected onSubmit(event: Event): void {
    event.preventDefault();
    const name = this.name().trim();
    const email = this.email().trim();

    if (!name || !email) {
      this.error.set('Please enter your name and your email address.');
      return;
    }
    if (!/^\S+@\S+\.\S+$/.test(email)) {
      this.error.set('Please enter a valid email address.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.auth.startRegistration({ name, email, role: this.role() }).subscribe({
      next: () => {
        this.loading.set(false);
        this.sent.set(true);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(getErrorMessage(err));
      },
    });
  }

  // Back to the form (keeps what was typed so a typo in the email can be fixed)
  protected reset(): void {
    this.sent.set(false);
  }
}
