// Mirrors the backend enum Grade. ALL is for videos that suit every grade.
export const GRADES = ['GRADE_7', 'GRADE_8', 'GRADE_9', 'ALL'] as const;
export type Grade = (typeof GRADES)[number];
