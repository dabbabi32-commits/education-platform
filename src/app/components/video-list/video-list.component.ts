import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { GRADES, Grade } from '../../models/grade.model';
import { SUBJECTS, Subject } from '../../models/subject.model';
import { Video } from '../../models/video.model';
import { AuthService } from '../../services/auth.service';
import { VideoService } from '../../services/video.service';
import { getErrorMessage } from '../../utils/error.util';
import { formatSize, gradeLabel, subjectLabel } from '../../utils/label.util';

@Component({
  selector: 'app-video-list',
  imports: [RouterLink],
  templateUrl: './video-list.component.html',
})
export class VideoListComponent implements OnInit {
  private readonly videos = inject(VideoService);
  private readonly auth = inject(AuthService);

  protected readonly subjects = SUBJECTS;
  protected readonly grades = GRADES;
  protected readonly subjectLabel = subjectLabel;
  protected readonly gradeLabel = gradeLabel;
  protected readonly formatSize = formatSize;

  protected readonly subject = signal<Subject | ''>('');
  protected readonly grade = signal<Grade | ''>('');
  protected readonly items = signal<Video[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  protected canUpload(): boolean {
    return this.auth.hasAnyRole(['ADMIN', 'TEACHER']);
  }

  protected onSubjectChange(event: Event): void {
    this.subject.set((event.target as HTMLSelectElement).value as Subject | '');
    this.load();
  }

  protected onGradeChange(event: Event): void {
    this.grade.set((event.target as HTMLSelectElement).value as Grade | '');
    this.load();
  }

  private load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.videos
      .list({ subject: this.subject() || undefined, grade: this.grade() || undefined })
      .subscribe({
        next: (videos) => {
          this.items.set(videos);
          this.loading.set(false);
        },
        error: (err) => {
          this.error.set(getErrorMessage(err));
          this.loading.set(false);
        },
      });
  }
}
