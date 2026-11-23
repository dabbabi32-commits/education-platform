import { DatePipe } from '@angular/common';
import { Component, HostListener, OnInit, inject, signal } from '@angular/core';
import { ACCOUNT_STATUSES, AccountStatus } from '../../models/account-status.model';
import { Grade, SPECIFIC_GRADES } from '../../models/grade.model';
import { ROLES, Role } from '../../models/role.model';
import { Subject } from '../../models/subject.model';
import { SubscriptionInfo } from '../../models/subscription.model';
import { User } from '../../models/user.model';
import { AuthService } from '../../services/auth.service';
import { PendingAccountsService } from '../../services/pending-accounts.service';
import { PricingService } from '../../services/pricing.service';
import { SubscriptionService } from '../../services/subscription.service';
import { UserService } from '../../services/user.service';
import { getErrorMessage } from '../../utils/error.util';
import { accountStatusLabel, formatDate, gradeLabel, roleLabel, subjectLabel } from '../../utils/label.util';

// Admin page: the accounts. For a student: choose the subjects they can watch (after they paid), renew in advance.
// For anybody: fix a mistake made while signing up (never the password).
@Component({
  selector: 'app-users-admin',
  imports: [DatePipe],
  templateUrl: './users-admin.component.html',
})
export class UsersAdminComponent implements OnInit {
  private readonly users = inject(UserService);
  private readonly auth = inject(AuthService);
  private readonly pending = inject(PendingAccountsService);
  private readonly subscriptionService = inject(SubscriptionService);
  protected readonly pricing = inject(PricingService);

  protected readonly roles = ROLES;
  protected readonly statuses = ACCOUNT_STATUSES;
  protected readonly grades = SPECIFIC_GRADES;
  protected readonly monthOptions = [1, 2, 3, 4, 5, 6, 12];
  protected readonly roleLabel = roleLabel;
  protected readonly accountStatusLabel = accountStatusLabel;
  protected readonly subjectLabel = subjectLabel;
  protected readonly formatDate = formatDate;

  // The page opens on what needs attention: students who never subscribed
  protected readonly role = signal<Role | ''>('STUDENT');
  protected readonly status = signal<AccountStatus | ''>('PENDING');

  protected readonly items = signal<User[]>([]);
  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  // Subscriptions panel
  protected readonly subscriptionsOf = signal<User | null>(null);
  protected readonly infos = signal<SubscriptionInfo[]>([]);
  protected readonly months = signal(1);

  // Edit panel
  protected readonly editing = signal<User | null>(null);
  protected readonly editName = signal('');
  protected readonly editAccountName = signal('');
  protected readonly editEmail = signal('');
  protected readonly editPhone = signal('');
  protected readonly editGrade = signal<Grade | ''>('');

  ngOnInit(): void {
    this.pricing.refresh();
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

  // ---- subscriptions ----

  protected openSubscriptions(user: User): void {
    this.closeEdit();
    this.subscriptionsOf.set(user);
    this.infos.set([]);
    this.error.set(null);
    this.success.set(null);
    this.subscriptionService.ofStudent(user.id).subscribe({
      next: (infos) => this.infos.set(infos),
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  protected closeSubscriptions(): void {
    this.subscriptionsOf.set(null);
  }

  protected onMonthsChange(event: Event): void {
    this.months.set(Number((event.target as HTMLSelectElement).value));
  }

  protected isRunning(info: SubscriptionInfo): boolean {
    return info.state === 'ACTIVE' || info.state === 'EXPIRING_SOON';
  }

  protected price(subject: Subject): string {
    const amount = this.pricing.priceOf(subject)?.amount;
    return amount === null || amount === undefined ? '' : `${amount} ${this.pricing.data()?.currency ?? ''} / month`;
  }

  // Starts a subscription, or renews it. A running subscription gets the new months AFTER its current end.
  protected grant(info: SubscriptionInfo): void {
    const student = this.subscriptionsOf();
    if (!student) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.subscriptionService.grant(student.id, info.subject, this.months()).subscribe({
      next: (infos) => {
        this.infos.set(infos);
        this.busy.set(false);
        this.success.set(
          `${subjectLabel(info.subject)}: ${this.months()} month(s) ${this.isRunning(info) ? 'added' : 'started'} for ${student.name}.`,
        );
        this.pending.refresh();
        this.load();
      },
      error: (err) => this.failed(err),
    });
  }

  protected cancelSubscription(info: SubscriptionInfo): void {
    const student = this.subscriptionsOf();
    if (!student || info.id === null) {
      return;
    }
    if (!window.confirm(`Cancel the ${subjectLabel(info.subject)} subscription of ${student.name} now?`)) {
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.subscriptionService.cancel(info.id).subscribe({
      next: (infos) => {
        this.infos.set(infos);
        this.busy.set(false);
        this.success.set(`The ${subjectLabel(info.subject)} subscription of ${student.name} was cancelled.`);
        this.pending.refresh();
        this.load();
      },
      error: (err) => this.failed(err),
    });
  }

  // ---- editing an account ----

  protected openEdit(user: User): void {
    this.closeSubscriptions();
    this.editing.set(user);
    this.editName.set(user.name);
    this.editAccountName.set(user.accountName);
    this.editEmail.set(user.email ?? '');
    this.editPhone.set(user.phoneNumber ?? '');
    this.editGrade.set(user.grades.find((g) => g !== 'ALL') ?? '');
    this.error.set(null);
    this.success.set(null);
  }

  protected closeEdit(): void {
    this.editing.set(null);
  }

  protected onSaveEdit(event: Event): void {
    event.preventDefault();
    const user = this.editing();
    if (!user) {
      return;
    }
    const name = this.editName().trim();
    const accountName = this.editAccountName().trim();
    const phone = this.editPhone().trim();
    if (!name) {
      this.error.set('Please enter a name.');
      return;
    }
    if (accountName.length < 3 || accountName.length > 30) {
      this.error.set('The account name must have between 3 and 30 characters.');
      return;
    }
    if (user.role === 'STUDENT' && !this.editGrade()) {
      this.error.set('A student needs a grade.');
      return;
    }
    if (phone && !/^\+?[0-9 ]{6,20}$/.test(phone)) {
      this.error.set('The phone number can only contain digits, spaces and an optional + at the start.');
      return;
    }

    this.busy.set(true);
    this.error.set(null);
    this.users
      .updateProfile(user.id, {
        name,
        accountName,
        email: this.editEmail().trim() || null,
        phoneNumber: phone || null,
        grade: user.role === 'STUDENT' ? this.editGrade() || null : null,
      })
      .subscribe({
        next: (saved) => {
          this.busy.set(false);
          this.editing.set(null);
          this.success.set(`The account of ${saved.name} was updated.`);
          this.load();
        },
        error: (err) => this.failed(err),
      });
  }

  // ---- deleting ----

  protected remove(user: User): void {
    if (!window.confirm(`Delete the account of ${user.name}? Their watch history and subscriptions are deleted too. This cannot be undone.`)) {
      return;
    }
    this.busy.set(true);
    this.users.deleteUser(user.id).subscribe({
      next: () => {
        this.busy.set(false);
        this.error.set(null);
        this.success.set(`${user.name} was deleted.`);
        this.closeSubscriptions();
        this.closeEdit();
        this.pending.refresh();
        this.load();
      },
      error: (err) => this.failed(err),
    });
  }

  // ---- the windows ----

  // Escape closes the window that is open
  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.subscriptionsOf()) {
      this.closeSubscriptions();
    } else if (this.editing()) {
      this.requestCloseEdit();
    }
  }

  // Only a press on the dark area itself closes the window, not a press inside it
  protected onBackdrop(event: MouseEvent, which: 'subscriptions' | 'edit'): void {
    if (event.target !== event.currentTarget) {
      return;
    }
    if (which === 'subscriptions') {
      this.closeSubscriptions();
    } else {
      this.requestCloseEdit();
    }
  }

  // Closing the edit window with typed changes would lose them: ask first
  protected requestCloseEdit(): void {
    if (this.editIsDirty() && !window.confirm('Close without saving your changes?')) {
      return;
    }
    this.closeEdit();
  }

  private editIsDirty(): boolean {
    const user = this.editing();
    if (!user) {
      return false;
    }
    return (
      this.editName() !== user.name ||
      this.editAccountName() !== user.accountName ||
      this.editEmail() !== (user.email ?? '') ||
      this.editPhone() !== (user.phoneNumber ?? '') ||
      this.editGrade() !== (user.grades.find((g) => g !== 'ALL') ?? '')
    );
  }

  private failed(err: unknown): void {
    this.busy.set(false);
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
