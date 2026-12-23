import { Component, inject } from '@angular/core';
import { AuthService } from './auth.service';

/**
 * Shown when an authenticated user has no active consultant link (e.g. PENDING/DISABLED).
 */
@Component({
  selector: 'app-unauthorized',
  standalone: true,
  template: `
    <div class="card notice-page">
      <h1 class="page-title">Access not yet available</h1>
      <p>Your account is signed in but isn't linked to an active consultant workspace yet.
         Please contact your administrator.</p>
      <button type="button" class="btn btn-primary mt-md" (click)="logout()">Sign out</button>
    </div>
  `
})
export class UnauthorizedComponent {
  private readonly auth = inject(AuthService);
  logout(): void { this.auth.logout(); }
}
