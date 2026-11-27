import { Component, inject, signal } from '@angular/core';
import { Chapter } from '../../models/chapter.model';
import { Grade, SPECIFIC_GRADES } from '../../models/grade.model';
import { CHAPTER_SUBJECTS, Subject } from '../../models/subject.model';
import { ChapterService } from '../../services/chapter.service';
import { LibraryService } from '../../services/library.service';
import { getErrorMessage } from '../../utils/error.util';
import { gradeLabel, subjectLabel } from '../../utils/label.util';

// Admin page: create the chapters of a subject for a grade (the first one is number 1, and so on)
@Component({
  selector: 'app-chapter-form',
  templateUrl: './chapter-form.component.html',
})
export class ChapterFormComponent {
  private readonly chapterService = inject(ChapterService);
  private readonly library = inject(LibraryService);

  protected readonly subjects = CHAPTER_SUBJECTS;
  protected readonly grades = SPECIFIC_GRADES;
  protected readonly subjectLabel = subjectLabel;
  protected readonly gradeLabel = gradeLabel;

  protected readonly name = signal('');
  protected readonly subject = signal<Subject>('MATH');
  protected readonly grade = signal<Grade>('GRADE_7');

  // The chapters that already exist for this subject and grade
  protected readonly existing = signal<Chapter[]>([]);

  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  constructor() {
    this.loadExisting();
  }

  protected onSubjectChange(event: Event): void {
    this.subject.set((event.target as HTMLSelectElement).value as Subject);
    this.loadExisting();
  }

  protected onGradeChange(event: Event): void {
    this.grade.set((event.target as HTMLSelectElement).value as Grade);
    this.loadExisting();
  }

  private loadExisting(): void {
    this.chapterService.list({ subject: this.subject(), grade: this.grade() }).subscribe({
      next: (chapters) => this.existing.set(chapters),
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  protected onSubmit(event: Event): void {
    event.preventDefault();
    const name = this.name().trim();
    this.success.set(null);

    if (!name) {
      this.error.set('Please enter a name for the chapter.');
      return;
    }

    this.loading.set(true);
    this.error.set(null);
    this.chapterService.create({ name, subject: this.subject(), grade: this.grade() }).subscribe({
      next: (chapter) => {
        this.loading.set(false);
        this.success.set(`Chapter "${chapter.name}" created.`);
        this.name.set('');
        this.loadExisting();
        this.library.refresh(); // it appears in the sidebar
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(getErrorMessage(err));
      },
    });
  }

  protected onDelete(chapter: Chapter): void {
    if (!window.confirm(`Delete the chapter "${chapter.name}"?`)) {
      return;
    }
    this.success.set(null);
    this.chapterService.delete(chapter.id).subscribe({
      next: () => {
        this.error.set(null);
        this.loadExisting();
        this.library.refresh();
      },
      // For example: the chapter still contains videos
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }
}
