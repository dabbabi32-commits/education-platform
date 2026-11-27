import { Grade } from './grade.model';
import { Subject } from './subject.model';
import { Video } from './video.model';

// Backend: ChapterResponse
export interface Chapter {
  id: number;
  name: string;
  subject: Subject;
  grade: Grade;
  position: number;
  unspecified: boolean; // the chapter where videos wait that are not in a chapter yet (or are outdated)
}

// Backend: CreateChapterRequest (admin only). Subject is never OTHER, grade is never ALL.
export interface CreateChapterRequest {
  name: string;
  subject: Subject;
  grade: Grade;
}

// Backend: ChapterWithVideos: one entry of the sidebar
export interface ChapterWithVideos extends Chapter {
  videos: Video[];
}

// Backend: LibraryResponse: the whole sidebar. otherVideos = videos without a chapter.
export interface Library {
  chapters: ChapterWithVideos[];
  otherVideos: Video[];
}

// ---- organizing the courses (admin) ----

// One chapter and the ids of its videos, in order
export interface ChapterArrangement {
  chapterId: number;
  videoIds: number[];
}

// Everything the page shows for ONE subject and grade, in order (the Unspecified chapter included)
export interface ArrangementRequest {
  subject: Subject;
  grade: Grade;
  chapters: ChapterArrangement[];
}

export interface ArrangementResult {
  changed: boolean;
  summary: string;
}

// Who changed what, and when
export interface ChangeLogEntry {
  id: number;
  createdAt: string;
  actorName: string;
  description: string;
}
