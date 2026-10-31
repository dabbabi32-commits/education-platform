import { TitleCasePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-home',
  imports: [TitleCasePipe, RouterLink],
  templateUrl: './home.component.html',
})
export class HomeComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly user = this.auth.currentUser;

  protected isAdmin(): boolean {
    return this.auth.hasRole('ADMIN');
  }

  protected canWatch(): boolean {
    return this.auth.hasAnyRole(['STUDENT', 'TEACHER', 'ADMIN']);
  }

  protected canUpload(): boolean {
    return this.auth.hasAnyRole(['ADMIN', 'TEACHER']);
  }

  protected logout(): void {
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}
