import { TitleCasePipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Subject } from '../../models/subject.model';
import { SubscriptionInfo } from '../../models/subscription.model';
import { AuthService } from '../../services/auth.service';
import { PricingService } from '../../services/pricing.service';
import { SubscriptionService } from '../../services/subscription.service';
import { formatDate, subjectLabel } from '../../utils/label.util';

@Component({
  selector: 'app-home',
  imports: [TitleCasePipe, RouterLink],
  templateUrl: './home.component.html',
})
export class HomeComponent {
  private readonly auth = inject(AuthService);
  protected readonly subscriptions = inject(SubscriptionService);
  protected readonly pricing = inject(PricingService);
  protected readonly subjectLabel = subjectLabel;

  protected readonly user = this.auth.currentUser;
  protected readonly isStudent = computed(() => this.user()?.role === 'STUDENT');
  protected readonly isParent = computed(() => this.user()?.role === 'PARENT');

  protected canWatch(): boolean {
    return this.auth.hasAnyRole(['STUDENT', 'TEACHER', 'ADMIN']);
  }

  protected stateText(info: SubscriptionInfo): string {
    const day = info.lastDay ? formatDate(info.lastDay) : '';
    switch (info.state) {
      case 'ACTIVE':
        return `Active until ${day}`;
      case 'EXPIRING_SOON':
        return `Ends on ${day} (${info.daysLeft} day(s) left)`;
      case 'EXPIRED':
        return `Ended on ${day}`;
      default:
        return 'Not subscribed';
    }
  }

  protected price(subject: Subject): string {
    const amount = this.pricing.priceOf(subject)?.amount;
    return amount === null || amount === undefined ? '' : `${amount} ${this.pricing.data()?.currency ?? ''} / month`;
  }
}
