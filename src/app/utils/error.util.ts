import { HttpErrorResponse } from '@angular/common/http';
import { ApiError } from '../models/api-error.model';

// Turns any error from an HTTP call into a message you can show to the user
export function getErrorMessage(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'Cannot reach the server. Is the backend running?';
    }
    const body = err.error as Partial<ApiError> | null;
    if (body?.fields) {
      return Object.entries(body.fields)
        .map(([field, message]) => `${field}: ${message}`)
        .join('; ');
    }
    if (body?.message) {
      return body.message;
    }
    return `Request failed (${err.status})`;
  }
  return 'Unexpected error';
}
