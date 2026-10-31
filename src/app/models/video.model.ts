import { Grade } from './grade.model';
import { Subject } from './subject.model';

export interface VideoSummary {
  id: number;
  title: string;
}

// Backend: VideoResponse. watched / locked / missingPrerequisites are about the person asking
// (only students are ever locked; teachers and admins can watch everything).
export interface Video {
  id: number;
  title: string;
  description: string;
  subject: Subject;
  grade: Grade;
  uploaderId: number;
  uploaderName: string;
  prerequisites: VideoSummary[];
  watched: boolean;
  locked: boolean;
  missingPrerequisites: VideoSummary[];
  sizeBytes: number;
  createdAt: string;
}

// The "metadata" part of the upload (the video file is sent next to it)
export interface CreateVideoRequest {
  title: string;
  description: string;
  subject: Subject;
  grade: Grade;
  prerequisiteIds: number[];
}

// Backend: PlaybackResponse. The token goes in the video link.
export interface PlaybackResponse {
  token: string;
  expiresAt: string;
}
