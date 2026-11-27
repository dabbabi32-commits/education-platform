import { Component, ElementRef, HostListener, OnInit, computed, effect, inject, signal, untracked } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { AccountStatus } from '../../models/account-status.model';
import { ChapterWithVideos } from '../../models/chapter.model';
import { SubscriptionInfo } from '../../models/subscription.model';
import { SPECIFIC_GRADES, Grade } from '../../models/grade.model';
import { SUBJECTS, Subject } from '../../models/subject.model';
import { AuthService } from '../../services/auth.service';
import { LibraryService } from '../../services/library.service';
import { PendingAccountsService } from '../../services/pending-accounts.service';
import { BannerService } from '../../services/banner.service';
import { PricingService } from '../../services/pricing.service';
import { SubscriptionService } from '../../services/subscription.service';
import { formatDate, gradeLabel, subjectLabel } from '../../utils/label.util';

// A heading of the sidebar ("Math", or "Math · Grade 7" for teachers and admins) and its chapters
interface ChapterGroup {
  key: string;
  heading: string;
  chapters: ChapterWithVideos[];
}

// The screen every logged-in person sees: top bar (account menu on the right),
// sidebar (actions, filters, chapters and their videos) and, in the rest of the screen, the current page.
@Component({
  selector: 'app-shell',
  imports: [RouterLink, RouterOutlet],
  templateUrl: './shell.component.html',
})
export class ShellComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  protected readonly library = inject(LibraryService);
  protected readonly pending = inject(PendingAccountsService);
  protected readonly subscriptions = inject(SubscriptionService);
  protected readonly pricing = inject(PricingService);
  protected readonly banners = inject(BannerService);

  protected readonly user = this.auth.currentUser;
  protected readonly subjects = SUBJECTS;
  protected readonly specificGrades = SPECIFIC_GRADES;
  protected readonly subjectLabel = subjectLabel;
  protected readonly gradeLabel = gradeLabel;
  protected readonly formatDate = formatDate;

  protected readonly menuOpen = signal(false);
  protected readonly expanded = signal<number[]>([]); // ids of the chapters that are open
  protected readonly currentVideoId = signal<number | null>(this.parseVideoId(this.router.url));

  protected readonly isStudent = computed(() => this.user()?.role === 'STUDENT');
  // Students are PENDING until an admin activates them, DISABLED when their subscription is over
  protected readonly accountStatus = computed<AccountStatus>(() => this.user()?.accountStatus ?? 'ACTIVE');
  protected readonly studentGrade = computed<Grade | null>(
    () => this.user()?.grades.find((g) => g !== 'ALL') ?? null,
  );

  // Chapters grouped under a heading, in the order the server sent them (subject, grade, position)
  protected readonly groups = computed<ChapterGroup[]>(() => {
    const groups: ChapterGroup[] = [];
    for (const chapter of this.library.chapters()) {
      const key = `${chapter.subject}|${chapter.grade}`;
      let group = groups.find((g) => g.key === key);
      if (!group) {
        const heading = this.isStudent()
          ? subjectLabel(chapter.subject)
          : `${subjectLabel(chapter.subject)} · ${gradeLabel(chapter.grade)}`;
        group = { key, heading, chapters: [] };
        groups.push(group);
      }
      group.chapters.push(chapter);
    }
    return groups;
  });

  // ---- banners for students and parents ----

  // The text of the banner at the top: the active offers, or else the prices
  protected readonly promoText = computed(() => {
    const data = this.pricing.data();
    if (!data) {
      return '';
    }
    if (data.offers.length > 0) {
      return data.offers.map((o) => o.title).join(' · ');
    }
    const prices = data.prices
      .filter((p) => p.amount !== null)
      .map((p) => `${subjectLabel(p.subject)} ${p.amount} ${data.currency} / month`);
    return prices.length > 0 ? 'Prices: ' + prices.join(' · ') : '';
  });
  // A banner is closed by its key. A new offer, price or warning has a new key, so it shows up again.
  protected readonly promoKey = computed(() => 'promo:' + this.promoText());
  protected readonly showPromo = computed(
    () => (this.isStudent() || this.isParent()) && this.promoText() !== '' && !this.banners.isDismissed(this.promoKey()),
  );

  // A subscription in its last 4 days, and one that ended in the last 2 weeks
  protected readonly expiringSubscriptions = computed(() =>
    this.subscriptions
      .mine()
      .filter((s) => s.state === 'EXPIRING_SOON' && !this.banners.isDismissed(this.expiringKey(s))),
  );
  protected readonly recentlyEnded = computed(() =>
    this.subscriptions
      .mine()
      .filter(
        (s) => s.state === 'EXPIRED' && (s.daysSinceEnd ?? 99) <= 14 && !this.banners.isDismissed(this.endedKey(s)),
      ),
  );

  constructor() {
    // Know which video is open (to highlight it), whenever the address changes
    this.router.events
      .pipe(
        filter((event): event is NavigationEnd => event instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.currentVideoId.set(this.parseVideoId(this.router.url)));

    // Keep the chapter of the open video expanded
    effect(() => {
      const id = this.currentVideoId();
      const chapter = this.library.chapters().find((c) => c.videos.some((v) => v.id === id));
      if (chapter && !untracked(this.expanded).includes(chapter.id)) {
        this.expanded.update((ids) => [...ids, chapter.id]);
      }
    });
  }

  ngOnInit(): void {
    this.library.reset();
    this.auth.refreshCurrentUser(); // picks up an activation done since the login
    if (this.canBrowse()) {
      this.library.refresh();
    }
    if (this.isAdmin()) {
      this.pending.refresh();
    }
    if (this.isStudent()) {
      this.subscriptions.refreshMine();
    }
    if (this.isStudent() || this.isParent()) {
      this.pricing.refresh();
    }
  }

  // The same subject with the same last day is the same warning (a renewal changes the last day: a new warning)
  protected expiringKey(s: SubscriptionInfo): string {
    return `expiring:${s.subject}:${s.lastDay}`;
  }

  protected endedKey(s: SubscriptionInfo): string {
    return `ended:${s.subject}:${s.lastDay}`;
  }

  // True if the student can watch at least one subject right now (until the answer arrives, say yes)
  protected hasSubscription(): boolean {
    return (
      !this.subscriptions.loaded() ||
      this.subscriptions.mine().some((s) => s.state === 'ACTIVE' || s.state === 'EXPIRING_SOON')
    );
  }

  protected isParent(): boolean {
    return this.auth.hasRole('PARENT');
  }

  protected isAdmin(): boolean {
    return this.auth.hasRole('ADMIN');
  }

  protected canUpload(): boolean {
    return this.auth.hasAnyRole(['ADMIN', 'TEACHER']);
  }

  // Parents have no videos for now
  protected canBrowse(): boolean {
    return this.auth.hasAnyRole(['STUDENT', 'TEACHER', 'ADMIN']);
  }

  protected hasNothingToShow(): boolean {
    return (
      !this.library.loading() &&
      !this.library.error() &&
      this.library.chapters().length === 0 &&
      this.library.otherVideos().length === 0
    );
  }

  protected isOpen(chapterId: number): boolean {
    return this.expanded().includes(chapterId);
  }

  protected toggleChapter(chapterId: number): void {
    this.expanded.update((ids) => (ids.includes(chapterId) ? ids.filter((id) => id !== chapterId) : [...ids, chapterId]));
  }

  protected onSubjectChange(event: Event): void {
    this.library.setSubject((event.target as HTMLSelectElement).value as Subject | '');
  }

  protected onGradeChange(event: Event): void {
    this.library.setGrade((event.target as HTMLSelectElement).value as Grade | '');
  }

  protected toggleMenu(): void {
    this.menuOpen.update((open) => !open);
  }

  protected logout(): void {
    this.menuOpen.set(false);
    this.auth.logout();
    this.library.reset();
    this.router.navigate(['/login']);
  }

  // Close the account menu when clicking anywhere else, or pressing Escape
  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const account = this.host.nativeElement.querySelector('.account');
    if (account && !account.contains(event.target as Node)) {
      this.menuOpen.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.menuOpen.set(false);
  }

  // "/videos/12" -> 12, anything else (like /videos/upload) -> null
  private parseVideoId(url: string): number | null {
    const match = /\/videos\/(\d+)(?:[/?#]|$)/.exec(url);
    return match ? Number(match[1]) : null;
  }
}
