import { Routes } from '@angular/router';
import { CompleteRegistrationComponent } from './components/complete-registration/complete-registration.component';
import { ForgotPasswordComponent } from './components/forgot-password/forgot-password.component';
import { HomeComponent } from './components/home/home.component';
import { InviteUserComponent } from './components/invite-user/invite-user.component';
import { LoginComponent } from './components/login/login.component';
import { RegisterRequestComponent } from './components/register-request/register-request.component';
import { ResetPasswordComponent } from './components/reset-password/reset-password.component';
import { VideoListComponent } from './components/video-list/video-list.component';
import { VideoUploadComponent } from './components/video-upload/video-upload.component';
import { VideoWatchComponent } from './components/video-watch/video-watch.component';
import { authGuard, roleGuard } from './guards/auth.guard';

export const routes: Routes = [
  { path: 'register', component: RegisterRequestComponent },
  // The link in the email points here: /complete-registration?token=... (sign-up and invitations)
  { path: 'complete-registration', component: CompleteRegistrationComponent },
  { path: 'login', component: LoginComponent },
  { path: 'forgot-password', component: ForgotPasswordComponent },
  // The link in the password reset email points here: /reset-password?token=...
  { path: 'reset-password', component: ResetPasswordComponent },
  // The authGuard sends visitors who are not logged in to /login
  { path: 'home', component: HomeComponent, canActivate: [authGuard] },
  // Admin only: the roleGuard hides the page, the backend is what really enforces it
  { path: 'admin/invite', component: InviteUserComponent, canActivate: [roleGuard('ADMIN')] },
  // Videos. 'videos/upload' must stay above 'videos/:id', or "upload" would be read as a video id.
  { path: 'videos', component: VideoListComponent, canActivate: [roleGuard('STUDENT', 'TEACHER', 'ADMIN')] },
  { path: 'videos/upload', component: VideoUploadComponent, canActivate: [roleGuard('ADMIN', 'TEACHER')] },
  { path: 'videos/:id', component: VideoWatchComponent, canActivate: [roleGuard('STUDENT', 'TEACHER', 'ADMIN')] },
  { path: '', pathMatch: 'full', redirectTo: 'home' },
  { path: '**', redirectTo: 'home' },
];
