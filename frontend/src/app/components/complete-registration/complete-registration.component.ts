import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Grade, SPECIFIC_GRADES } from '../../models/grade.model';
import { RegistrationInfo } from '../../models/user.model';
import { AuthService } from '../../services/auth.service';
import { getErrorMessage } from '../../utils/error.util';
import { gradeLabel } from '../../utils/label.util';
import { PasswordFieldComponent } from '../password-field/password-field.component';

@Component({
  selector: 'app-complete-registration',
  imports: [PasswordFieldComponent, RouterLink],
  templateUrl: './complete-registration.component.html',
})
export class CompleteRegistrationComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  private token = '';

  protected readonly grades = SPECIFIC_GRADES;
  protected readonly gradeLabel = gradeLabel;

  protected readonly checking = signal(true);
  protected readonly linkError = signal<string | null>(null);
  protected readonly info = signal<RegistrationInfo | null>(null);

  protected readonly accountName = signal('');
  protected readonly password = signal('');
  protected readonly confirmPassword = signal('');
  protected readonly phone = signal('');
  protected readonly grade = signal<Grade | ''>('');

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
    this.auth.getRegistrationInfo(this.token).subscribe({
      next: (info) => {
        this.info.set(info);
        this.checking.set(false);
      },
      error: (err) => {
        this.linkError.set(getErrorMessage(err));
        this.checking.set(false);
      },
    });
  }

  protected isStudent(): boolean {
    return this.info()?.role === 'STUDENT';
  }

  protected onSubmit(event: Event): void {
    event.preventDefault();
    const accountName = this.accountName().trim();
    const phone = this.phone().trim();

    if (accountName.length < 3 || accountName.length > 30) {
      this.error.set('The account name must have between 3 and 30 characters.');
      return;
    }
    if (!this.password()) {
      this.error.set('Please choose a password.');
      return;
    }
    if (this.password() !== this.confirmPassword()) {
      this.error.set('The two passwords do not match.');
      return;
    }
    if (this.isStudent() && !this.grade()) {
      this.error.set('Please choose your grade.');
      return;
    }
    if (phone && !/^\+?[0-9 ]{6,20}$/.test(phone)) {
      this.error.set('The phone number can only contain digits, spaces and an optional + at the start.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.auth
      .completeRegistration({
        token: this.token,
        accountName,
        password: this.password(),
        phoneNumber: phone || undefined,
        grade: this.isStudent() ? this.grade() || undefined : undefined,
      })
      .subscribe({
        next: () => this.router.navigate(['/login'], { queryParams: { registered: 'true' } }),
        error: (err) => {
          this.loading.set(false);
          this.error.set(getErrorMessage(err));
        },
      });
  }
}
