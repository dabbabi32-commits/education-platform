import { Injectable, inject, signal } from '@angular/core';
import { ChapterWithVideos } from '../models/chapter.model';
import { Grade } from '../models/grade.model';
import { Subject } from '../models/subject.model';
import { Video } from '../models/video.model';
import { getErrorMessage } from '../utils/error.util';
import { VideoService } from './video.service';

// The sidebar's data (chapters with their videos) and its filters.
// Pages that change something (upload, delete, "watched"...) call refresh() so the sidebar stays up to date.
@Injectable({ providedIn: 'root' })
export class LibraryService {
  private readonly videos = inject(VideoService);

  readonly subject = signal<Subject | ''>('');
  readonly grade = signal<Grade | ''>('');

  readonly chapters = signal<ChapterWithVideos[]>([]);
  readonly otherVideos = signal<Video[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);

  setSubject(subject: Subject | ''): void {
    this.subject.set(subject);
    this.refresh();
  }

  setGrade(grade: Grade | ''): void {
    this.grade.set(grade);
    this.refresh();
  }

  refresh(): void {
    this.loading.set(true);
    this.videos
      .getLibrary({ subject: this.subject() || undefined, grade: this.grade() || undefined })
      .subscribe({
        next: (library) => {
          this.chapters.set(library.chapters);
          this.otherVideos.set(library.otherVideos);
          this.error.set(null);
          this.loading.set(false);
        },
        error: (err) => {
          this.error.set(getErrorMessage(err));
          this.loading.set(false);
        },
      });
  }

  // Forgets filters and data (a different person may log in next)
  reset(): void {
    this.subject.set('');
    this.grade.set('');
    this.chapters.set([]);
    this.otherVideos.set([]);
    this.error.set(null);
    this.loading.set(false);
  }
}
