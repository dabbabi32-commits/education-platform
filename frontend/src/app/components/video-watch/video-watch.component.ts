import { BackLinkComponent } from '../back-link/back-link.component';
import { Component, OnInit, inject, signal } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Video } from '../../models/video.model';
import { AuthService } from '../../services/auth.service';
import { LibraryService } from '../../services/library.service';
import { VideoService } from '../../services/video.service';
import { getErrorMessage } from '../../utils/error.util';
import { formatSize, gradeLabel, subjectLabel } from '../../utils/label.util';

@Component({
  selector: 'app-video-watch',
  imports: [BackLinkComponent, RouterLink],
  templateUrl: './video-watch.component.html',
})
export class VideoWatchComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly videos = inject(VideoService);
  private readonly library = inject(LibraryService);
  private readonly sanitizer = inject(DomSanitizer);

  protected readonly subjectLabel = subjectLabel;
  protected readonly gradeLabel = gradeLabel;
  protected readonly formatSize = formatSize;

  protected readonly video = signal<Video | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly playerUrl = signal<SafeResourceUrl | null>(null);
  protected readonly justWatched = signal(false);

  ngOnInit(): void {
    // Clicking another video in the sidebar only changes the address: the page is reused, so listen to it
    this.route.paramMap.subscribe((params) => this.show(Number(params.get('id'))));
  }

  private show(id: number): void {
    this.video.set(null);
    this.playerUrl.set(null);
    this.error.set(null);
    this.justWatched.set(false);
    this.loading.set(true);

    if (!Number.isInteger(id) || id <= 0) {
      this.error.set('This video address is not valid.');
      this.loading.set(false);
      return;
    }

    this.videos.get(id).subscribe({
      next: (video) => {
        this.video.set(video);
        this.loading.set(false);
        if (!video.locked) {
          this.startPlayback(video.id);
        }
      },
      error: (err) => {
        this.error.set(getErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  // The player never gets a permanent address: the server checks grade and prerequisites and
  // hands out a link that stops working after a while.
  private startPlayback(id: number): void {
    this.videos.startPlayback(id).subscribe({
      next: (playback) => {
        // The address is built by our own code (API address + signed token), so it is safe to trust here
        this.playerUrl.set(
          this.sanitizer.bypassSecurityTrustResourceUrl(this.videos.streamUrl(id, playback.token)),
        );
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  // The player reached the end: remember it, so the videos that need this one unlock
  protected onEnded(): void {
    const video = this.video();
    if (!video || !this.auth.hasRole('STUDENT') || video.watched) {
      return;
    }
    this.videos.markWatched(video.id).subscribe({
      next: () => {
        this.video.set({ ...video, watched: true });
        this.justWatched.set(true);
        this.library.refresh(); // the sidebar shows the tick and unlocks the next videos
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  protected canDelete(): boolean {
    const user = this.auth.currentUser();
    const video = this.video();
    return !!user && !!video && (user.role === 'ADMIN' || (user.role === 'TEACHER' && user.id === video.uploaderId));
  }

  protected onDelete(): void {
    const video = this.video();
    if (!video || !window.confirm(`Delete "${video.title}"? This cannot be undone.`)) {
      return;
    }
    this.videos.delete(video.id).subscribe({
      next: () => {
        this.library.refresh();
        this.router.navigate(['/home']);
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  // A light deterrent only: it hides the browser's "Save video as" menu. It does not stop a determined person.
  protected blockContextMenu(event: Event): void {
    event.preventDefault();
  }
}
