import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ACCOUNT_STATUSES, AccountStatus } from '../../models/account-status.model';
import { ROLES, Role } from '../../models/role.model';
import { User } from '../../models/user.model';
import { AuthService } from '../../services/auth.service';
import { PendingAccountsService } from '../../services/pending-accounts.service';
import { UserService } from '../../services/user.service';
import { getErrorMessage } from '../../utils/error.util';
import { accountStatusLabel, gradeLabel, roleLabel } from '../../utils/label.util';

// Admin page: see the accounts, activate students who are waiting, deactivate those whose subscription is over
@Component({
  selector: 'app-users-admin',
  imports: [DatePipe],
  templateUrl: './users-admin.component.html',
})
export class UsersAdminComponent implements OnInit {
  private readonly users = inject(UserService);
  private readonly auth = inject(AuthService);
  private readonly pending = inject(PendingAccountsService);

  protected readonly roles = ROLES;
  protected readonly statuses = ACCOUNT_STATUSES;
  protected readonly roleLabel = roleLabel;
  protected readonly accountStatusLabel = accountStatusLabel;

  // The page opens on what needs attention: students waiting for activation
  protected readonly role = signal<Role | ''>('STUDENT');
  protected readonly status = signal<AccountStatus | ''>('PENDING');

  protected readonly items = signal<User[]>([]);
  protected readonly loading = signal(true);
  protected readonly busyId = signal<number | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  protected onRoleChange(event: Event): void {
    this.role.set((event.target as HTMLSelectElement).value as Role | '');
    this.load();
  }

  protected onStatusChange(event: Event): void {
    this.status.set((event.target as HTMLSelectElement).value as AccountStatus | '');
    this.load();
  }

  protected isMe(user: User): boolean {
    return this.auth.currentUser()?.id === user.id;
  }

  protected gradeText(user: User): string {
    const grades = user.grades.filter((g) => g !== 'ALL').map((g) => gradeLabel(g));
    return grades.length > 0 ? grades.join(', ') : '—';
  }

  protected activate(user: User): void {
    this.changeStatus(user, 'ACTIVE', `${user.name} is now active. An email was sent.`);
  }

  protected deactivate(user: User): void {
    if (!window.confirm(`Deactivate ${user.name}? They will only see the Other videos.`)) {
      return;
    }
    this.changeStatus(user, 'DISABLED', `${user.name} is now deactivated.`);
  }

  protected remove(user: User): void {
    if (!window.confirm(`Delete the account of ${user.name}? Their watch history is deleted too. This cannot be undone.`)) {
      return;
    }
    this.busyId.set(user.id);
    this.users.deleteUser(user.id).subscribe({
      next: () => this.afterChange(`${user.name} was deleted.`),
      error: (err) => this.failed(err),
    });
  }

  private changeStatus(user: User, status: AccountStatus, message: string): void {
    this.busyId.set(user.id);
    this.users.changeStatus(user.id, status).subscribe({
      next: () => this.afterChange(message),
      error: (err) => this.failed(err),
    });
  }

  private afterChange(message: string): void {
    this.busyId.set(null);
    this.error.set(null);
    this.success.set(message);
    this.pending.refresh(); // the number next to "Users" in the sidebar
    this.load();
  }

  private failed(err: unknown): void {
    this.busyId.set(null);
    this.success.set(null);
    this.error.set(getErrorMessage(err));
  }

  private load(): void {
    this.loading.set(true);
    this.users
      .getAllUsers({ role: this.role() || undefined, status: this.status() || undefined })
      .subscribe({
        next: (users) => {
          this.items.set(users);
          this.loading.set(false);
        },
        error: (err) => {
          this.error.set(getErrorMessage(err));
          this.loading.set(false);
        },
      });
  }
}
