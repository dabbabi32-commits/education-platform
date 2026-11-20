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
