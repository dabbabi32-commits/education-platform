import { AccountStatus } from './account-status.model';
import { Grade } from './grade.model';
import { Role } from './role.model';
import { Subject } from './subject.model';

// Backend: PairingCodeResponse. The code looks like ABCD-EFGH.
export interface PairingCode {
  code: string;
  expiresAt: string;
}

// What the other person sees before confirming
export interface PairingPreview {
  ownerName: string;
  ownerRole: Role;
  ownerGrade: Grade | null;
  ownerEmailHint: string | null;
}

// A student gets their parent (0 or 1). A parent gets their students (0 to 4).
export interface LinkedAccount {
  linkId: number;
  accountId: number;
  name: string;
  role: Role;
  grade: Grade | null;
  linkedAt: string;
}

// What a parent sees about a child: counts only, never the titles of the videos
export interface ChapterProgress {
  chapterId: number;
  name: string;
  subject: Subject;
  totalVideos: number;
  watchedVideos: number;
}

export interface ChildProgress {
  studentId: number;
  name: string;
  grade: Grade | null;
  accountStatus: AccountStatus;
  totalVideos: number;
  watchedVideos: number;
  lastWatchedAt: string | null;
  chapters: ChapterProgress[];
}
