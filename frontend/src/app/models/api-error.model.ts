// Shape of the JSON errors returned by the backend
// (GlobalExceptionHandler and SecurityErrorHandler)
export interface ApiError {
  status: number;
  message: string;
  code?: string; // e.g. TOKEN_EXPIRED, TOKEN_INVALID, PASSWORD_CHANGED (401 errors), ACCESS_DENIED (403)
  fields?: Record<string, string>; // only for validation errors (400)
}
