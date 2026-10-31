import { HttpEventType } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { GRADES, Grade } from '../../models/grade.model';
import { SUBJECTS, Subject } from '../../models/subject.model';
import { Video } from '../../models/video.model';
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
export class VideoUploadComponent implements OnInit {
  private readonly videos = inject(VideoService);
  private readonly router = inject(Router);

  protected readonly subjects = SUBJECTS;
  protected readonly grades = GRADES;
  protected readonly subjectLabel = subjectLabel;
  protected readonly gradeLabel = gradeLabel;
  protected readonly formatSize = formatSize;

  protected readonly title = signal('');
  protected readonly description = signal('');
  protected readonly subject = signal<Subject>('MATH');
  protected readonly grade = signal<Grade>('ALL');
  protected readonly file = signal<File | null>(null);

  // The videos that can be chosen as prerequisites
  protected readonly existing = signal<Video[]>([]);
  protected readonly selected = signal<number[]>([]);

  protected readonly loading = signal(false);
  protected readonly progress = signal<number | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.videos.list().subscribe({
      next: (videos) => this.existing.set(videos),
      error: (err) => this.error.set(getErrorMessage(err)),
    });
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

  protected isSelected(id: number): boolean {
    return this.selected().includes(id);
  }

  protected togglePrerequisite(id: number, checked: boolean): void {
    this.selected.update((ids) => (checked ? [...ids, id] : ids.filter((x) => x !== id)));
  }

  protected onSubmit(event: Event): void {
    event.preventDefault();
    const title = this.title().trim();
    const file = this.file();

    if (!title) {
      this.error.set('Please enter a title.');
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
          prerequisiteIds: this.selected(),
        },
        file,
      )
      .subscribe({
        next: (event) => {
          if (event.type === HttpEventType.UploadProgress && event.total) {
            this.progress.set(Math.round((100 * event.loaded) / event.total));
          } else if (event.type === HttpEventType.Response) {
            this.router.navigate(['/videos']);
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
