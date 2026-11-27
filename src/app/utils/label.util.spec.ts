import { accountStatusLabel, formatDate, formatSize, gradeLabel, roleLabel, subjectLabel } from './label.util';

// Small tests for the pure helpers that turn backend values into readable text.
// Put this file in src/app/utils/ (next to label.util.ts).
describe('label.util', () => {
  it('writes readable grade names', () => {
    expect(gradeLabel('GRADE_7')).toBe('Grade 7');
    expect(gradeLabel('GRADE_9')).toBe('Grade 9');
    expect(gradeLabel('ALL')).toBe('All grades');
  });

  it('writes readable subject and role names', () => {
    expect(subjectLabel('MATH')).toBe('Math');
    expect(subjectLabel('PHYSICS')).toBe('Physics');
    expect(roleLabel('PARENT')).toBe('Parent');
  });

  it('writes readable account statuses', () => {
    expect(accountStatusLabel('PENDING')).toBe('Pending');
    expect(accountStatusLabel('ACTIVE')).toBe('Active');
    expect(accountStatusLabel('DISABLED')).toBe('Deactivated');
  });

  it('formats file sizes', () => {
    expect(formatSize(500)).toBe('1 KB');
    expect(formatSize(2 * 1024 * 1024)).toBe('2.0 MB');
    expect(formatSize(3 * 1024 * 1024 * 1024)).toBe('3.00 GB');
  });

  it('formats a date', () => {
    expect(formatDate('2026-12-20')).toBe('20 Dec 2026');
  });
});
