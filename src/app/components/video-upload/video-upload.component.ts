import { HttpEventType } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Chapter } from '../../models/chapter.model';
import { GRADES, Grade, SPECIFIC_GRADES } from '../../models/grade.model';
import { SUBJECTS, Subject } from '../../models/subject.model';
import { AuthService } from '../../services/auth.service';
import { ChapterService } from '../../services/chapter.service';
import { LibraryService } from '../../services/library.service';
import { VideoService } from '../../services/video.service';
import { getErrorMessage } from '../../utils/error.util';
import { formatSize, gradeLabel, subjectLabel } from '../../utils/label.util';

// Same limit as the backend (spring.servlet.multipart.max-file-size)
const MAX_SIZE_BYTES = 500 * 1024 * 1024;

@Component({
  selector: 'app-video-upload',
  imports: [RouterLink],
  templateUrl: './video-upload.component.html',
})
export class VideoUploadComponent {
  private readonly videos = inject(VideoService);
  private readonly chapterService = inject(ChapterService);
  private readonly library = inject(LibraryService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly subjects = SUBJECTS;
  protected readonly subjectLabel = subjectLabel;
  protected readonly gradeLabel = gradeLabel;
  protected readonly formatSize = formatSize;

  protected readonly title = signal('');
  protected readonly description = signal('');
  protected readonly subject = signal<Subject>('MATH');
  protected readonly grade = signal<Grade>('GRADE_7');
  protected readonly chapterId = signal<number | null>(null);
  protected readonly file = signal<File | null>(null);

  // The chapters of this subject and grade
  protected readonly chapters = signal<Chapter[]>([]);

  protected readonly loading = signal(false);
  protected readonly progress = signal<number | null>(null);
  protected readonly error = signal<string | null>(null);

  // Every subject except OTHER needs a chapter, and a chapter belongs to one specific grade
  protected readonly needsChapter = computed(() => this.subject() !== 'OTHER');
  // The Unspecified chapter keeps a video away from students until an admin moves it into a chapter
  protected readonly chapterIsUnspecified = computed(
    () => this.chapters().find((c) => c.id === this.chapterId())?.unspecified ?? false,
  );
  protected readonly gradeOptions = computed<readonly Grade[]>(() =>
    this.subject() === 'OTHER' ? GRADES : SPECIFIC_GRADES,
  );

  constructor() {
    this.reloadChapters();
  }

  protected isAdmin(): boolean {
    return this.auth.hasRole('ADMIN');
  }

  protected onSubjectChange(event: Event): void {
    const subject = (event.target as HTMLSelectElement).value as Subject;
    this.subject.set(subject);
    if (subject !== 'OTHER' && this.grade() === 'ALL') {
      this.grade.set('GRADE_7'); // ALL only exists for videos without a chapter
    }
    this.reloadChapters();
  }

  protected onGradeChange(event: Event): void {
    this.grade.set((event.target as HTMLSelectElement).value as Grade);
    this.reloadChapters();
  }

  protected onChapterChange(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;
    this.chapterId.set(value ? Number(value) : null);
  }

  // Subject or grade changed: the chapter chosen so far no longer applies
  private reloadChapters(): void {
    this.chapterId.set(null);
    this.chapters.set([]);
    if (this.subject() !== 'OTHER') {
      this.chapterService.list({ subject: this.subject(), grade: this.grade() }).subscribe({
        next: (chapters) => this.chapters.set(chapters),
        error: (err) => this.error.set(getErrorMessage(err)),
      });
    }
  }

  protected onFileChange(event: Event): void {
    const chosen = (event.target as HTMLInputElement).files?.item(0) ?? null;
    this.file.set(null);
    if (!chosen) {
      return;
    }
    if (chosen.type !== 'video/mp4' && chosen.type !== 'video/webm') {
      this.error.set('Only MP4 and WebM videos are accepted.');
      return;
    }
    if (chosen.size > MAX_SIZE_BYTES) {
      this.error.set(`The file is too large (${formatSize(chosen.size)}). The limit is ${formatSize(MAX_SIZE_BYTES)}.`);
      return;
    }
    this.error.set(null);
    this.file.set(chosen);
  }

  protected onSubmit(event: Event): void {
    event.preventDefault();
    const title = this.title().trim();
    const file = this.file();

    if (!title) {
      this.error.set('Please enter a title.');
      return;
    }
    if (this.needsChapter() && this.chapterId() === null) {
      this.error.set('Please choose a chapter.');
      return;
    }
    if (!file) {
      this.error.set('Please choose a video file (MP4 or WebM).');
      return;
    }

    this.loading.set(true);
    this.progress.set(0);
    this.error.set(null);
    this.videos
      .upload(
        {
          title,
          description: this.description().trim(),
          subject: this.subject(),
          grade: this.grade(),
          chapterId: this.needsChapter() ? this.chapterId() : null,
        },
        file,
      )
      .subscribe({
        next: (event) => {
          if (event.type === HttpEventType.UploadProgress && event.total) {
            this.progress.set(Math.round((100 * event.loaded) / event.total));
          } else if (event.type === HttpEventType.Response) {
            this.library.refresh(); // the new video appears in the sidebar
            this.router.navigate(event.body ? ['/videos', event.body.id] : ['/home']);
          }
        },
        error: (err) => {
          this.loading.set(false);
          this.progress.set(null);
          this.error.set(getErrorMessage(err));
        },
      });
  }
}
