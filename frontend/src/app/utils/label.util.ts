import { AccountStatus } from '../models/account-status.model';
import { Grade } from '../models/grade.model';
import { Role } from '../models/role.model';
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

export function roleLabel(role: Role): string {
  return role.toLowerCase().replace(/^./, (c) => c.toUpperCase());
}

export function accountStatusLabel(status: AccountStatus): string {
  switch (status) {
    case 'PENDING':
      return 'Pending';
    case 'ACTIVE':
      return 'Active';
    default:
      return 'Deactivated';
  }
}

// "2026-12-20" -> "20 Dec 2026"
export function formatDate(isoDate: string): string {
  return new Date(isoDate + 'T00:00:00').toLocaleDateString('en-GB', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  });
}
