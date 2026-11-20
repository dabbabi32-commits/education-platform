// Mirrors the backend enum Grade. ALL is for videos that suit every grade (subject OTHER only).
export const GRADES = ['GRADE_7', 'GRADE_8', 'GRADE_9', 'ALL'] as const;
export type Grade = (typeof GRADES)[number];

// The real school grades: what a student picks, and what a chapter belongs to
export const SPECIFIC_GRADES = ['GRADE_7', 'GRADE_8', 'GRADE_9'] as const;
