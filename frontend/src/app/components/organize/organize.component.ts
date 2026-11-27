import {
  CdkDrag,
  CdkDragDrop,
  CdkDragHandle,
  CdkDropList,
  moveItemInArray,
  transferArrayItem,
} from '@angular/cdk/drag-drop';
import { DatePipe } from '@angular/common';
import { Component, HostListener, OnInit, computed, inject, signal } from '@angular/core';
import { HasUnsavedChanges } from '../../guards/unsaved-changes.guard';
import { ChangeLogEntry } from '../../models/chapter.model';
import { Grade, SPECIFIC_GRADES } from '../../models/grade.model';
import { CHAPTER_SUBJECTS, Subject } from '../../models/subject.model';
import { ChapterService } from '../../services/chapter.service';
import { LibraryService } from '../../services/library.service';
import { VideoService } from '../../services/video.service';
import { getErrorMessage } from '../../utils/error.util';
import { gradeLabel, subjectLabel } from '../../utils/label.util';

interface DraftVideo {
  id: number;
  title: string;
  description: string;
}

interface DraftChapter {
  id: number;
  name: string;
  unspecified: boolean;
  videos: DraftVideo[];
}

// Admin page: put the chapters and the videos in order, move videos between chapters, rename things.
// Dragging only changes the picture on screen (the "draft"). Nothing reaches the server until the admin clicks
// "Review and save" and confirms. One subject and one grade at a time.
@Component({
  selector: 'app-organize',
  imports: [CdkDrag, CdkDragHandle, CdkDropList, DatePipe],
  templateUrl: './organize.component.html',
})
export class OrganizeComponent implements OnInit, HasUnsavedChanges {
  private readonly videos = inject(VideoService);
  private readonly chapterService = inject(ChapterService);
  private readonly library = inject(LibraryService);

  protected readonly subjects = CHAPTER_SUBJECTS;
  protected readonly grades = SPECIFIC_GRADES;
  protected readonly subjectLabel = subjectLabel;
  protected readonly gradeLabel = gradeLabel;

  protected readonly subject = signal<Subject>('MATH');
  protected readonly grade = signal<Grade>('GRADE_7');

  // What the server has, and what is on screen (it changes while the admin drags)
  protected readonly original = signal<DraftChapter[]>([]);
  protected readonly draft = signal<DraftChapter[]>([]);

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly reviewing = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);
  protected readonly history = signal<ChangeLogEntry[]>([]);

  // Renaming a chapter and editing a video (each has its own Save button)
  protected readonly editingChapterId = signal<number | null>(null);
  protected readonly chapterNameInput = signal('');
  protected readonly editingVideoId = signal<number | null>(null);
  protected readonly videoTitleInput = signal('');
  protected readonly videoDescriptionInput = signal('');

  protected readonly regularChapters = computed(() => this.draft().filter((c) => !c.unspecified));
  protected readonly unspecifiedChapter = computed(() => this.draft().find((c) => c.unspecified) ?? null);
  // Videos can only move between the chapters of the same subject and grade, which is what this page shows
  protected readonly videoListIds = computed(() => this.draft().map((c) => 'videos-' + c.id));

  protected readonly dirty = computed(() => this.signature(this.draft()) !== this.signature(this.original()));
  protected readonly changes = computed(() => this.describeChanges());

  ngOnInit(): void {
    this.load();
  }

  // Used by the guard that asks before leaving the page
  hasUnsavedChanges(): boolean {
    return this.dirty();
  }

  // Closing the tab or reloading the page with unsaved changes
  @HostListener('window:beforeunload', ['$event'])
  onBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.dirty()) {
      event.preventDefault();
    }
  }

  // ---- choosing what to organize ----

  protected onSubjectChange(event: Event): void {
    const select = event.target as HTMLSelectElement;
    if (!this.confirmLeaveDraft()) {
      select.value = this.subject();
      return;
    }
    this.subject.set(select.value as Subject);
    this.load();
  }

  protected onGradeChange(event: Event): void {
    const select = event.target as HTMLSelectElement;
    if (!this.confirmLeaveDraft()) {
      select.value = this.grade();
      return;
    }
    this.grade.set(select.value as Grade);
    this.load();
  }

  protected reload(): void {
    if (this.confirmLeaveDraft()) {
      this.load();
    }
  }

  private confirmLeaveDraft(): boolean {
    return !this.dirty() || window.confirm('You have changes that are not saved. This will discard them. Continue?');
  }

  private load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.reviewing.set(false);
    this.editingChapterId.set(null);
    this.editingVideoId.set(null);
    this.videos.getLibrary({ subject: this.subject(), grade: this.grade() }).subscribe({
      next: (library) => {
        const chapters: DraftChapter[] = library.chapters.map((c) => ({
          id: c.id,
          name: c.name,
          unspecified: c.unspecified,
          videos: c.videos.map((v) => ({ id: v.id, title: v.title, description: v.description })),
        }));
        this.original.set(this.copy(chapters));
        this.draft.set(this.copy(chapters));
        this.loading.set(false);
        this.loadHistory();
      },
      error: (err) => {
        this.error.set(getErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  private loadHistory(): void {
    this.chapterService.changes({ subject: this.subject(), grade: this.grade() }).subscribe({
      next: (entries) => this.history.set(entries),
      error: () => this.history.set([]),
    });
  }

  // ---- dragging (changes the draft only) ----

  protected dropChapter(event: CdkDragDrop<unknown>): void {
    if (event.previousIndex === event.currentIndex) {
      return;
    }
    const regular = [...this.regularChapters()];
    moveItemInArray(regular, event.previousIndex, event.currentIndex);
    const unspecified = this.unspecifiedChapter();
    this.draft.set(unspecified ? [...regular, unspecified] : regular); // the Unspecified chapter stays last
    this.success.set(null);
  }

  protected dropVideo(event: CdkDragDrop<unknown>): void {
    const from = this.chapterIdOfList(event.previousContainer.id);
    const to = this.chapterIdOfList(event.container.id);
    const chapters = this.draft().map((c) => ({ ...c, videos: [...c.videos] }));
    const source = chapters.find((c) => c.id === from);
    const target = chapters.find((c) => c.id === to);
    if (!source || !target) {
      return;
    }
    if (source === target) {
      if (event.previousIndex === event.currentIndex) {
        return;
      }
      moveItemInArray(target.videos, event.previousIndex, event.currentIndex);
    } else {
      transferArrayItem(source.videos, target.videos, event.previousIndex, event.currentIndex);
    }
    this.draft.set(chapters);
    this.success.set(null);
  }

  private chapterIdOfList(listId: string): number {
    return Number(listId.replace('videos-', ''));
  }

  // ---- review, save, discard ----

  protected review(): void {
    this.error.set(null);
    this.reviewing.set(true);
  }

  protected discard(): void {
    if (!window.confirm('Discard all the changes that are not saved?')) {
      return;
    }
    this.draft.set(this.copy(this.original()));
    this.reviewing.set(false);
  }

  // Only reachable from the review box: the admin has seen the list of changes and confirmed
  protected save(): void {
    this.saving.set(true);
    this.error.set(null);
    this.chapterService
      .arrange({
        subject: this.subject(),
        grade: this.grade(),
        chapters: this.draft().map((c) => ({ chapterId: c.id, videoIds: c.videos.map((v) => v.id) })),
      })
      .subscribe({
        next: (result) => {
          this.saving.set(false);
          this.success.set(result.changed ? `Saved: ${result.summary}.` : 'There was nothing to save.');
          this.load(); // shows what the server really has now
          this.library.refresh(); // the sidebar follows
        },
        error: (err) => {
          this.saving.set(false);
          this.reviewing.set(false);
          this.error.set(getErrorMessage(err));
        },
      });
  }

  // ---- renaming a chapter ----

  protected startRenameChapter(chapter: DraftChapter): void {
    this.editingChapterId.set(chapter.id);
    this.chapterNameInput.set(chapter.name);
  }

  protected cancelRenameChapter(): void {
    this.editingChapterId.set(null);
  }

  protected saveRenameChapter(chapter: DraftChapter): void {
    const name = this.chapterNameInput().trim();
    if (!name) {
      this.error.set('Please enter a name for the chapter.');
      return;
    }
    this.chapterService.rename(chapter.id, name).subscribe({
      next: (saved) => {
        this.setChapterName(saved.id, saved.name);
        this.editingChapterId.set(null);
        this.error.set(null);
        this.success.set('The chapter was renamed.');
        this.loadHistory();
        this.library.refresh();
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  // A rename is saved on its own: it must not touch the order the admin is arranging
  private setChapterName(id: number, name: string): void {
    const apply = (chapters: DraftChapter[]) => chapters.map((c) => (c.id === id ? { ...c, name } : c));
    this.original.update(apply);
    this.draft.update(apply);
  }

  // ---- deleting an empty chapter ----

  protected canDeleteChapter(chapter: DraftChapter): boolean {
    return !this.dirty() && !chapter.unspecified && chapter.videos.length === 0;
  }

  protected deleteChapter(chapter: DraftChapter): void {
    if (!window.confirm(`Delete the empty chapter "${chapter.name}"?`)) {
      return;
    }
    this.chapterService.delete(chapter.id).subscribe({
      next: () => {
        this.success.set('The chapter was deleted.');
        this.load();
        this.library.refresh();
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  // ---- editing a video: title and description ----

  protected startEditVideo(video: DraftVideo): void {
    this.editingVideoId.set(video.id);
    this.videoTitleInput.set(video.title);
    this.videoDescriptionInput.set(video.description);
  }

  protected cancelEditVideo(): void {
    this.editingVideoId.set(null);
  }

  protected saveVideo(video: DraftVideo): void {
    const title = this.videoTitleInput().trim();
    if (!title) {
      this.error.set('A video needs a title.');
      return;
    }
    this.videos.update(video.id, { title, description: this.videoDescriptionInput().trim() }).subscribe({
      next: (saved) => {
        this.setVideoText(saved.id, saved.title, saved.description);
        this.editingVideoId.set(null);
        this.error.set(null);
        this.success.set('The video was updated.');
        this.loadHistory();
        this.library.refresh();
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  private setVideoText(id: number, title: string, description: string): void {
    const apply = (chapters: DraftChapter[]) =>
      chapters.map((c) => ({ ...c, videos: c.videos.map((v) => (v.id === id ? { ...v, title, description } : v)) }));
    this.original.update(apply);
    this.draft.update(apply);
  }

  // ---- helpers ----

  private copy(chapters: DraftChapter[]): DraftChapter[] {
    return chapters.map((c) => ({ ...c, videos: c.videos.map((v) => ({ ...v })) }));
  }

  // Which chapter every video is in, and in which order: two arrangements are the same if this is the same
  private signature(chapters: DraftChapter[]): string {
    return JSON.stringify(chapters.map((c) => [c.id, c.videos.map((v) => v.id)]));
  }

  // The changes in words, for the review box
  private describeChanges(): { moves: string[]; reordered: string[]; chapterOrder: string | null; empty: boolean } {
    const before = this.original();
    const after = this.draft();
    const nameOf = new Map(before.map((c) => [c.id, c.name]));
    const chapterBefore = new Map<number, number>();
    before.forEach((c) => c.videos.forEach((v) => chapterBefore.set(v.id, c.id)));

    const moves: string[] = [];
    const reordered: string[] = [];
    for (const chapter of after) {
      for (const video of chapter.videos) {
        const from = chapterBefore.get(video.id);
        if (from !== undefined && from !== chapter.id) {
          moves.push(`“${video.title}” moves from ${nameOf.get(from)} to ${chapter.name}`);
        }
      }
      const beforeIds = before.find((c) => c.id === chapter.id)?.videos.map((v) => v.id) ?? [];
      const afterIds = chapter.videos.map((v) => v.id);
      const stayingBefore = beforeIds.filter((id) => afterIds.includes(id));
      const stayingAfter = afterIds.filter((id) => beforeIds.includes(id));
      if (stayingBefore.join() !== stayingAfter.join()) {
        reordered.push(chapter.name);
      }
    }

    const orderBefore = before.filter((c) => !c.unspecified).map((c) => c.id).join();
    const regularAfter = after.filter((c) => !c.unspecified);
    const chapterOrder =
      orderBefore !== regularAfter.map((c) => c.id).join()
        ? regularAfter.map((c, i) => `${i + 1}. ${c.name}`).join(', ')
        : null;

    return { moves, reordered, chapterOrder, empty: moves.length === 0 && reordered.length === 0 && chapterOrder === null };
  }
}
