import { TitleCasePipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-home',
  imports: [TitleCasePipe],
  templateUrl: './home.component.html',
})
export class HomeComponent {
  private readonly auth = inject(AuthService);

  protected readonly user = this.auth.currentUser;
  protected readonly isStudent = computed(() => this.user()?.role === 'STUDENT');
  protected readonly isParent = computed(() => this.user()?.role === 'PARENT');
  protected readonly accountStatus = computed(() => this.user()?.accountStatus ?? 'ACTIVE');

  protected canWatch(): boolean {
    return this.auth.hasAnyRole(['STUDENT', 'TEACHER', 'ADMIN']);
  }
}
