import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../config/api.config';
import { Chapter, CreateChapterRequest } from '../models/chapter.model';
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

  // ADMIN: only an empty chapter can be deleted
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
