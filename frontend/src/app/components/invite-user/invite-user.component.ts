import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Role } from '../../models/role.model';
import { UserService } from '../../services/user.service';
import { getErrorMessage } from '../../utils/error.util';

// Admin page: invite a teacher or another admin. They receive an email and choose
// their own account name and password, so the admin never handles a password.
@Component({
  selector: 'app-invite-user',
  imports: [RouterLink],
  templateUrl: './invite-user.component.html',
})
export class InviteUserComponent {
  private readonly users = inject(UserService);

  protected readonly name = signal('');
  protected readonly email = signal('');
  protected readonly role = signal<Role>('TEACHER');

  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  protected onSubmit(event: Event): void {
    event.preventDefault();
    const name = this.name().trim();
    const email = this.email().trim();

    this.success.set(null);
    if (!name || !email) {
      this.error.set('Please enter the name and the email address.');
      return;
    }
    if (!/^\S+@\S+\.\S+$/.test(email)) {
      this.error.set('Please enter a valid email address.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.users.inviteUser({ name, email, role: this.role() }).subscribe({
      next: () => {
        this.loading.set(false);
        this.success.set(`Invitation sent to ${email}.`);
        this.name.set('');
        this.email.set('');
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(getErrorMessage(err));
      },
    });
  }
}
