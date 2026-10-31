// Mirrors the backend enum Subject
export const SUBJECTS = ['MATH', 'PHYSICS', 'OTHER'] as const;
export type Subject = (typeof SUBJECTS)[number];
