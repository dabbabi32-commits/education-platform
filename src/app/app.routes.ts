import { Routes } from '@angular/router';
import { AccountComponent } from './components/account/account.component';
import { ChapterFormComponent } from './components/chapter-form/chapter-form.component';
import { ChildrenComponent } from './components/children/children.component';
import { CompleteRegistrationComponent } from './components/complete-registration/complete-registration.component';
import { ForgotPasswordComponent } from './components/forgot-password/forgot-password.component';
import { HomeComponent } from './components/home/home.component';
import { InviteUserComponent } from './components/invite-user/invite-user.component';
import { LoginComponent } from './components/login/login.component';
import { OrganizeComponent } from './components/organize/organize.component';
import { RegisterRequestComponent } from './components/register-request/register-request.component';
import { ResetPasswordComponent } from './components/reset-password/reset-password.component';
import { PricesAdminComponent } from './components/prices-admin/prices-admin.component';
import { PricesComponent } from './components/prices/prices.component';
import { SettingsComponent } from './components/settings/settings.component';
import { ShellComponent } from './components/shell/shell.component';
import { UsersAdminComponent } from './components/users-admin/users-admin.component';
import { VideoUploadComponent } from './components/video-upload/video-upload.component';
import { VideoWatchComponent } from './components/video-watch/video-watch.component';
import { authGuard, roleGuard } from './guards/auth.guard';
import { unsavedChangesGuard } from './guards/unsaved-changes.guard';

export const routes: Routes = [
  // Pages for people who are not logged in
  { path: 'register', component: RegisterRequestComponent },
  // The link in the email points here: /complete-registration?token=... (sign-up and invitations)
  { path: 'complete-registration', component: CompleteRegistrationComponent },
  { path: 'login', component: LoginComponent },
  { path: 'forgot-password', component: ForgotPasswordComponent },
  // The link in the password reset email points here: /reset-password?token=...
  { path: 'reset-password', component: ResetPasswordComponent },

  // Everything else lives inside the shell: top bar + sidebar + the page in the rest of the screen.
  // The authGuard sends visitors who are not logged in to /login.
  {
    path: '',
    component: ShellComponent,
    canActivate: [authGuard],
    children: [
      { path: 'home', component: HomeComponent },
      // 'videos/upload' must stay above 'videos/:id', or "upload" would be read as a video id
      { path: 'videos/upload', component: VideoUploadComponent, canActivate: [roleGuard('ADMIN', 'TEACHER')] },
      { path: 'videos/:id', component: VideoWatchComponent, canActivate: [roleGuard('STUDENT', 'TEACHER', 'ADMIN')] },
      { path: 'chapters/new', component: ChapterFormComponent, canActivate: [roleGuard('ADMIN')] },
      { path: 'admin/invite', component: InviteUserComponent, canActivate: [roleGuard('ADMIN')] },
      { path: 'admin/users', component: UsersAdminComponent, canActivate: [roleGuard('ADMIN')] },
      // The page asks before leaving when there are changes that are not saved yet
      {
        path: 'admin/organize',
        component: OrganizeComponent,
        canActivate: [roleGuard('ADMIN')],
        canDeactivate: [unsavedChangesGuard],
      },
      // My account. 'pair' is the page the QR code opens: the same page, with the code filled in.
      { path: 'account', component: AccountComponent },
      { path: 'pair', component: AccountComponent, canActivate: [roleGuard('STUDENT', 'PARENT')] },
      { path: 'children', component: ChildrenComponent, canActivate: [roleGuard('PARENT')] },
      { path: 'settings', component: SettingsComponent },
      // Prices and offers: everybody who is logged in can see them, the admin edits them
      { path: 'prices', component: PricesComponent },
      { path: 'admin/prices', component: PricesAdminComponent, canActivate: [roleGuard('ADMIN')] },
      { path: '', pathMatch: 'full', redirectTo: 'home' },
    ],
  },
  { path: '**', redirectTo: 'home' },
];
