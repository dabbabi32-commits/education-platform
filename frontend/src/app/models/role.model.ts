// Mirrors the backend enum Role
export const ROLES = ['ADMIN', 'STUDENT', 'TEACHER', 'PARENT'] as const;
export type Role = (typeof ROLES)[number];
