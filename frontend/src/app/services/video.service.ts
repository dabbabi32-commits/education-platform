import { HttpClient, HttpEvent, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../config/api.config';
import { Grade } from '../models/grade.model';
import { Subject } from '../models/subject.model';
import { Library } from '../models/chapter.model';
import { CreateVideoRequest, PlaybackResponse, UpdateVideoRequest, Video } from '../models/video.model';

// One method per endpoint of the backend VideoController
@Injectable({ providedIn: 'root' })
export class VideoService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/videos`;

  // ADMIN, TEACHER. Returns events so the page can show a progress bar while the file goes up.
  upload(metadata: CreateVideoRequest, file: File): Observable<HttpEvent<Video>> {
    const form = new FormData();
    form.append('metadata', new Blob([JSON.stringify(metadata)], { type: 'application/json' }));
    form.append('file', file);
    return this.http.post<Video>(this.baseUrl, form, { reportProgress: true, observe: 'events' });
  }

  // STUDENT, TEACHER, ADMIN. A video for ALL grades shows up whatever grade is asked for.
  list(filters: { subject?: Subject; grade?: Grade } = {}): Observable<Video[]> {
    let params = new HttpParams();
    if (filters.subject) {
      params = params.set('subject', filters.subject);
    }
    if (filters.grade) {
      params = params.set('grade', filters.grade);
    }
    return this.http.get<Video[]>(this.baseUrl, { params });
  }

  // STUDENT, TEACHER, ADMIN: the whole sidebar (chapters with their videos). A student always gets their own
  // grade whatever is asked; teachers and admins can filter by grade and subject.
  getLibrary(filters: { subject?: Subject; grade?: Grade } = {}): Observable<Library> {
    let params = new HttpParams();
    if (filters.subject) {
      params = params.set('subject', filters.subject);
    }
    if (filters.grade) {
      params = params.set('grade', filters.grade);
    }
    return this.http.get<Library>(`${this.baseUrl}/library`, { params });
  }

  // STUDENT: the videos already watched
  getWatched(): Observable<Video[]> {
    return this.http.get<Video[]>(`${this.baseUrl}/watched`);
  }

  get(id: number): Observable<Video> {
    return this.http.get<Video>(`${this.baseUrl}/${id}`);
  }

  // Asks the server for permission to watch (403 if a prerequisite is missing) and gets a short-lived token
  startPlayback(id: number): Observable<PlaybackResponse> {
    return this.http.post<PlaybackResponse>(`${this.baseUrl}/${id}/playback`, null);
  }

  // The address the <video> element loads. It has to carry the token because a <video> cannot send headers.
  streamUrl(id: number, token: string): string {
    return `${this.baseUrl}/${id}/stream?token=${encodeURIComponent(token)}`;
  }

  // STUDENT: called at the end of a video, it unlocks the videos that need this one
  markWatched(id: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${id}/watched`, null);
  }

  // ADMIN: rename a video or change its description
  update(id: number, request: UpdateVideoRequest): Observable<Video> {
    return this.http.put<Video>(`${this.baseUrl}/${id}`, request);
  }

  // ADMIN, or the TEACHER who uploaded it
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
