import { Component, OnInit } from '@angular/core';
import { RouterOutlet, RouterLink, RouterLinkActive, Router, NavigationEnd } from '@angular/router';
import { CommonModule } from '@angular/common';
import { filter } from 'rxjs/operators';
import { AuthService } from './core/auth/auth.service';
import { isFullWidthPage } from './core/util/layout.util';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.css']
})
export class AppComponent implements OnInit {
  isFullWidth = true;
  consultantId = '';

  constructor(private router: Router, public auth: AuthService) {
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd)
    ).subscribe(event => {
      const url = event.urlAfterRedirects;
      this.isFullWidth = isFullWidthPage(url);

      const match = url.match(/\/consultant\/([^/]+)/);
      this.consultantId = match ? match[1] : '';
    });
  }

  /** Consultant id for sidebar links: the one in the URL, or the logged-in user's own (e.g. on /admin). */
  get navConsultantId(): string {
    return this.consultantId || (this.auth.currentUser()?.consultantId ?? '');
  }

  ngOnInit(): void {
    // Load the app profile once the Keycloak session is resolved.
    this.auth.initialize().subscribe(() => {
      if (this.auth.isAuthenticated()) {
        this.auth.loadProfile().subscribe({ error: () => {} });
      }
    });
  }

  get isAdminConsultant(): boolean {
    return this.auth.currentUser()?.consultantAdmin ?? false;
  }

  logout(): void {
    this.auth.logout();
  }
}
