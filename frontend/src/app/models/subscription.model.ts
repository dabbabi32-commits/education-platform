import { Subject } from './subject.model';

// ACTIVE, EXPIRING_SOON (4 days or fewer left), EXPIRED, or NONE (never subscribed)
export type SubscriptionState = 'ACTIVE' | 'EXPIRING_SOON' | 'EXPIRED' | 'NONE';

// Backend: SubscriptionInfoResponse. One per subject that needs a subscription (Math, Physics).
// lastDay = the last day with access. daysLeft counts today. daysSinceEnd is only set when EXPIRED.
export interface SubscriptionInfo {
  id: number | null; // null when never subscribed
  subject: Subject;
  state: SubscriptionState;
  lastDay: string | null;
  daysLeft: number | null;
  daysSinceEnd: number | null;
}

// Admin: starts a subscription or renews it (also in advance), for 1 to 12 months
export interface GrantSubscriptionRequest {
  studentId: number;
  subject: Subject;
  months: number;
}
