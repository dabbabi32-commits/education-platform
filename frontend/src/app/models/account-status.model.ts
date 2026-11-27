// Mirrors the backend enum AccountStatus. Only students are ever PENDING or DISABLED.
export const ACCOUNT_STATUSES = ['PENDING', 'ACTIVE', 'DISABLED'] as const;
export type AccountStatus = (typeof ACCOUNT_STATUSES)[number];
