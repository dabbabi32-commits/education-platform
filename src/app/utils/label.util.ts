import { Grade } from '../models/grade.model';
import { Subject } from '../models/subject.model';

// Readable names for the backend enum values
export function gradeLabel(grade: Grade): string {
  return grade === 'ALL' ? 'All grades' : grade.replace('_', ' ').toLowerCase().replace(/^./, (c) => c.toUpperCase());
}

export function subjectLabel(subject: Subject): string {
  return subject.toLowerCase().replace(/^./, (c) => c.toUpperCase());
}

export function formatSize(bytes: number): string {
  if (bytes < 1024 * 1024) {
    return `${Math.max(1, Math.round(bytes / 1024))} KB`;
  }
  if (bytes < 1024 * 1024 * 1024) {
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }
  return `${(bytes / (1024 * 1024 * 1024)).toFixed(2)} GB`;
}
