import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../config/api.config';
import {
  ArrangementRequest,
  ArrangementResult,
  ChangeLogEntry,
  Chapter,
  CreateChapterRequest,
} from '../models/chapter.model';
import { Grade } from '../models/grade.model';
import { Subject } from '../models/subject.model';

// One method per endpoint of the backend ChapterController
@Injectable({ providedIn: 'root' })
export class ChapterService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/chapters`;

  // ADMIN
  create(request: CreateChapterRequest): Observable<Chapter> {
    return this.http.post<Chapter>(this.baseUrl, request);
  }

  // ADMIN, TEACHER: used to choose a chapter when uploading a video
  list(filters: { subject?: Subject; grade?: Grade } = {}): Observable<Chapter[]> {
    let params = new HttpParams();
    if (filters.subject) {
      params = params.set('subject', filters.subject);
    }
    if (filters.grade) {
      params = params.set('grade', filters.grade);
    }
    return this.http.get<Chapter[]>(this.baseUrl, { params });
  }

  // ADMIN: not for the Unspecified chapter
  rename(id: number, name: string): Observable<Chapter> {
    return this.http.put<Chapter>(`${this.baseUrl}/${id}`, { name });
  }

  // ADMIN: saves the new order of the chapters and the new place of the videos (409 if the courses changed meanwhile)
  arrange(request: ArrangementRequest): Observable<ArrangementResult> {
    return this.http.put<ArrangementResult>(`${this.baseUrl}/arrangement`, request);
  }

  // ADMIN: who changed what (the 30 latest entries) for one subject and grade
  changes(filters: { subject?: Subject; grade?: Grade } = {}): Observable<ChangeLogEntry[]> {
    let params = new HttpParams();
    if (filters.subject) {
      params = params.set('subject', filters.subject);
    }
    if (filters.grade) {
      params = params.set('grade', filters.grade);
    }
    return this.http.get<ChangeLogEntry[]>(`${this.baseUrl}/changes`, { params });
  }

  // ADMIN: only an empty chapter can be deleted, and never the Unspecified one
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
