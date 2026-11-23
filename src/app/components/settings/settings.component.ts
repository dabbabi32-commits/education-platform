import { BackLinkComponent } from '../back-link/back-link.component';
import { Component, computed, inject, signal } from '@angular/core';
import { AuthService } from '../../services/auth.service';
import { UserService } from '../../services/user.service';
import { getErrorMessage } from '../../utils/error.util';

// Settings of the person who is logged in. For now: the emails about the subscriptions.
@Component({
  selector: 'app-settings',
  imports: [BackLinkComponent],
  templateUrl: './settings.component.html',
})
export class SettingsComponent {
  private readonly auth = inject(AuthService);
  private readonly users = inject(UserService);

  protected readonly user = this.auth.currentUser;
  protected readonly isStudent = computed(() => this.user()?.role === 'STUDENT');
  protected readonly emailsOn = computed(() => this.user()?.emailNotifications ?? true);

  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  protected onToggle(event: Event): void {
    const box = event.target as HTMLInputElement;
    const wanted = box.checked;
    this.saving.set(true);
    this.error.set(null);
    this.success.set(null);
    this.users.updateSettings(wanted).subscribe({
      next: (user) => {
        this.auth.setCurrentUser(user);
        this.saving.set(false);
        this.success.set(wanted ? 'You will receive the emails about your subscriptions.' : 'You will no longer receive the emails about your subscriptions.');
      },
      error: (err) => {
        box.checked = !wanted; // nothing was saved: put the box back
        this.saving.set(false);
        this.error.set(getErrorMessage(err));
      },
    });
  }
}
