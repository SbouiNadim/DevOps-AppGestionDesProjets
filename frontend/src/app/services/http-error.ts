import { HttpErrorResponse } from '@angular/common/http';

/** Shows the backend's error message to the user instead of failing silently. */
export function showHttpError(err: HttpErrorResponse): void {
  const detail = err.error?.message || err.error?.detail || err.message;
  alert(`Erreur ${err.status || ''} : ${detail}`);
}
