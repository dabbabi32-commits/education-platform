import { Injectable, inject, signal } from '@angular/core';
import { UserService } from './user.service';

// How many students wait for activation (the number shown next to "Users" in the sidebar, for admins)
@Injectable({ providedIn: 'root' })
export class PendingAccountsService {
  private readonly users = inject(UserService);

  readonly count = signal(0);

  refresh(): void {
    this.users.getAllUsers({ role: 'STUDENT', status: 'PENDING' }).subscribe({
      next: (pending) => this.count.set(pending.length),
      error: () => this.count.set(0),
    });
  }
}
