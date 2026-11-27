// Mirrors the backend enum Subject
export const SUBJECTS = ['MATH', 'PHYSICS', 'OTHER'] as const;
export type Subject = (typeof SUBJECTS)[number];

// Subjects that have chapters (every subject except OTHER)
export const CHAPTER_SUBJECTS = ['MATH', 'PHYSICS'] as const;
