// Mirrors the backend enum Grade
export const GRADES = ['GRADE_7', 'GRADE_8', 'GRADE_9'] as const;
export type Grade = (typeof GRADES)[number];
