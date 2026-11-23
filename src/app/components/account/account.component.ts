import { BackLinkComponent } from '../back-link/back-link.component';
import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { toDataURL } from 'qrcode';
import { LinkedAccount, PairingCode, PairingPreview } from '../../models/pairing.model';
import { AuthService } from '../../services/auth.service';
import { PairingService } from '../../services/pairing.service';
import { getErrorMessage } from '../../utils/error.util';
import { gradeLabel, roleLabel } from '../../utils/label.util';

// Same limit as the backend (a parent can be linked with up to 4 students, a student with 1 parent)
const MAX_STUDENTS = 4;

// "My account": the account details and, for students and parents, the linking of the two accounts.
// One of them shows a code (or a QR code), the other one enters it, sees who owns it and confirms.
// The page is also opened by the QR code: /pair?code=ABCDEFGH
@Component({
  selector: 'app-account',
  imports: [BackLinkComponent, DatePipe],
  templateUrl: './account.component.html',
})
export class AccountComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly pairing = inject(PairingService);
  private readonly route = inject(ActivatedRoute);

  protected readonly roleLabel = roleLabel;
  protected readonly gradeLabel = gradeLabel;
  protected readonly maxStudents = MAX_STUDENTS;

  protected readonly user = this.auth.currentUser;
  protected readonly canPair = computed(() => this.user()?.role === 'STUDENT' || this.user()?.role === 'PARENT');
  protected readonly isParent = computed(() => this.user()?.role === 'PARENT');

  protected readonly links = signal<LinkedAccount[]>([]);
  protected readonly loadingLinks = signal(true);
  // A student can have 1 parent, a parent up to 4 students
  protected readonly hasRoom = computed(() =>
    this.isParent() ? this.links().length < MAX_STUDENTS : this.links().length === 0,
  );

  // My own code, to show to the other person
  protected readonly myCode = signal<PairingCode | null>(null);
  protected readonly qrUrl = signal<string | null>(null);
  protected readonly showQr = signal(false);

  // The other person's code, typed here (or coming from the QR code)
  protected readonly codeInput = signal('');
  protected readonly preview = signal<PairingPreview | null>(null);

  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  ngOnInit(): void {
    this.loadLinks();
    const code = this.route.snapshot.queryParamMap.get('code');
    if (code && this.canPair()) {
      this.codeInput.set(code);
      this.checkCode();
    }
  }

  private loadLinks(): void {
    if (!this.canPair()) {
      this.loadingLinks.set(false);
      return;
    }
    this.pairing.list().subscribe({
      next: (links) => {
        this.links.set(links);
        this.loadingLinks.set(false);
      },
      error: (err) => {
        this.error.set(getErrorMessage(err));
        this.loadingLinks.set(false);
      },
    });
  }

  // ---- show my code ----

  protected generateCode(): void {
    this.busy.set(true);
    this.error.set(null);
    this.success.set(null);
    this.pairing.createCode().subscribe({
      next: (code) => {
        this.myCode.set(code);
        this.busy.set(false);
        this.makeQr(code.code);
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(getErrorMessage(err));
      },
    });
  }

  protected toggleQr(): void {
    this.showQr.update((shown) => !shown);
  }

  // The QR code holds a link that opens this page on the other phone with the code already filled in
  private makeQr(code: string): void {
    const link = `${window.location.origin}/pair?code=${encodeURIComponent(code.replace('-', ''))}`;
    toDataURL(link, { width: 240, margin: 1 })
      .then((dataUrl) => this.qrUrl.set(dataUrl))
      .catch(() => this.qrUrl.set(null));
  }

  // ---- enter the other person's code ----

  protected onCheck(event: Event): void {
    event.preventDefault();
    this.checkCode();
  }

  private checkCode(): void {
    const code = this.codeInput().trim();
    if (!code) {
      this.error.set('Please enter the code.');
      return;
    }
    this.busy.set(true);
    this.error.set(null);
    this.success.set(null);
    this.pairing.preview(code).subscribe({
      next: (preview) => {
        this.preview.set(preview);
        this.busy.set(false);
      },
      error: (err) => {
        this.preview.set(null);
        this.busy.set(false);
        this.error.set(getErrorMessage(err));
      },
    });
  }

  protected confirm(): void {
    this.busy.set(true);
    this.error.set(null);
    this.pairing.confirm(this.codeInput().trim()).subscribe({
      next: (link) => {
        this.busy.set(false);
        this.preview.set(null);
        this.codeInput.set('');
        this.myCode.set(null); // that code is used up
        this.success.set(`Your account is now linked with ${link.name}.`);
        this.loadLinks();
      },
      error: (err) => {
        this.busy.set(false);
        this.error.set(getErrorMessage(err));
      },
    });
  }

  protected cancelPreview(): void {
    this.preview.set(null);
    this.codeInput.set('');
  }

  // ---- linked accounts ----

  protected unlink(link: LinkedAccount): void {
    if (!window.confirm(`Unlink ${link.name}? You can link again later with a new code.`)) {
      return;
    }
    this.error.set(null);
    this.success.set(null);
    this.pairing.unlink(link.linkId).subscribe({
      next: () => {
        this.success.set(`${link.name} was unlinked.`);
        this.loadLinks();
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }
}
