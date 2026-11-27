import { Grade } from './grade.model';
import { Subject } from './subject.model';

export interface VideoSummary {
  id: number;
  title: string;
}

// Backend: VideoResponse. watched / locked / blockedBy are about the person asking.
// A student can only watch a video of a chapter after watching all the videos before it in that chapter:
// blockedBy lists the ones not watched yet. Teachers and admins are never locked.
export interface Video {
  id: number;
  title: string;
  description: string;
  subject: Subject;
  grade: Grade;
  chapterId: number | null; // null for videos of subject OTHER
  chapterName: string | null;
  uploaderId: number | null; // null for students: they do not get to see it
  uploaderName: string | null; // null for students
  watched: boolean;
  locked: boolean;
  blockedBy: VideoSummary[];
  sizeBytes: number | null; // null for students
  createdAt: string;
}

// The "metadata" part of the upload (the video file is sent next to it)
export interface CreateVideoRequest {
  title: string;
  description: string;
  subject: Subject;
  grade: Grade;
  chapterId: number | null; // required unless the subject is OTHER
}

// Backend: PlaybackResponse. The token goes in the video link.
export interface PlaybackResponse {
  token: string;
  expiresAt: string;
}

// Admin: rename a video or change its description
export interface UpdateVideoRequest {
  title: string;
  description: string;
}
