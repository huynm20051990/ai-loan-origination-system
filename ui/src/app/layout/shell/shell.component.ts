import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterOutlet, RouterLinkActive } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    RouterOutlet,
    RouterLinkActive,
    MatButtonModule,
    MatIconModule,
  ],
  template: `
    <div class="min-h-screen flex" style="background-color: #F4F6FA;">

      <!-- Mobile backdrop overlay -->
      @if (mobileMenuOpen()) {
        <div class="fixed inset-0 z-40"
             style="background: rgba(0,0,0,0.45); backdrop-filter: blur(1px);"
             (click)="mobileMenuOpen.set(false)"></div>
      }

      <!-- Sidebar — fixed on desktop, slide-in drawer on mobile -->
      <aside class="sidebar fixed top-0 left-0 h-screen flex flex-col z-50"
             [class.sidebar--open]="mobileMenuOpen()"
             [style.--role-color]="roleBadgeColor"
             style="width: 256px; background-color: white; border-right: 1px solid #E5E7EB; box-shadow: 2px 0 12px rgba(0,0,0,0.04);">

        <!-- Mobile-only close row -->
        <div class="sidebar-close-row px-4 py-3 flex items-center justify-between"
             style="border-bottom: 1px solid #F3F4F6;">
          <div class="flex items-center gap-2">
            <div class="flex items-center justify-center rounded-lg"
                 style="width: 28px; height: 28px; background-color: #1E3A8A;">
              <mat-icon style="color: #C9A227; font-size: 15px; width: 15px; height: 15px;">account_balance</mat-icon>
            </div>
            <span class="text-sm font-bold" style="color: #1E3A8A;">HomeFund</span>
          </div>
          <button class="flex items-center justify-center rounded-lg cursor-pointer"
                  style="width: 36px; height: 36px; background: #F3F4F6; border: none; color: #6B7280;"
                  (click)="mobileMenuOpen.set(false)">
            <mat-icon style="font-size: 18px; width: 18px; height: 18px;">close</mat-icon>
          </button>
        </div>

        <!-- User profile + sign out -->
        <div class="px-3 pt-4 pb-3" style="border-bottom: 1px solid #F3F4F6;">
          <div class="flex items-center gap-3 px-3 py-3 rounded-xl"
               [style.background-color]="roleBadgeColor + '10'">
            <div class="flex items-center justify-center rounded-full font-bold flex-shrink-0 text-white"
                 [style.background-color]="roleBadgeColor"
                 style="width: 36px; height: 36px; font-size: 14px;">
              {{ (displayName || 'U').charAt(0).toUpperCase() }}
            </div>
            <div class="min-w-0 flex-1">
              <p class="text-sm font-semibold truncate leading-tight" style="color: #111827;">{{ displayName }}</p>
              <span class="inline-flex items-center gap-1 mt-0.5">
                <span class="w-1.5 h-1.5 rounded-full flex-shrink-0" [style.background-color]="roleBadgeColor"></span>
                <span class="text-xs font-medium" [style.color]="roleBadgeColor">{{ role }}</span>
              </span>
            </div>
            <button class="sign-out-btn flex items-center justify-center rounded-lg flex-shrink-0 cursor-pointer"
                    style="width: 36px; height: 36px; background: transparent; border: none; color: #9CA3AF;"
                    title="Sign out"
                    (click)="logout()">
              <mat-icon style="font-size: 17px; width: 17px; height: 17px;">logout</mat-icon>
            </button>
          </div>
        </div>

        <!-- Nav links -->
        <nav class="flex-1 overflow-y-auto px-3 pt-5 pb-2">
          <p class="text-xs font-bold uppercase tracking-widest px-3 mb-3"
             style="color: #9CA3AF; letter-spacing: 0.1em;">Menu</p>

          @if (role === 'BANKER') {
            <a routerLink="/banker/applications" routerLinkActive="nav-active"
               class="nav-link flex items-center gap-3 px-3 py-3 rounded-xl mb-1 text-sm font-medium"
               style="color: #6B7280; text-decoration: none;"
               (click)="mobileMenuOpen.set(false)">
              <div class="nav-icon-wrap flex items-center justify-center rounded-lg"
                   style="width: 32px; height: 32px; background: #F3F4F6;">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">description</mat-icon>
              </div>
              Loan Applications
            </a>
          }

          @if (role === 'SELLER') {
            <a routerLink="/seller" [routerLinkActiveOptions]="{ exact: true }" routerLinkActive="nav-active"
               class="nav-link flex items-center gap-3 px-3 py-3 rounded-xl mb-1 text-sm font-medium"
               style="color: #6B7280; text-decoration: none;"
               (click)="mobileMenuOpen.set(false)">
              <div class="nav-icon-wrap flex items-center justify-center rounded-lg"
                   style="width: 32px; height: 32px; background: #F3F4F6;">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">home_work</mat-icon>
              </div>
              My Listings
            </a>
          }

          @if (role === 'BORROWER') {
            <a routerLink="/borrower/search" routerLinkActive="nav-active"
               class="nav-link flex items-center gap-3 px-3 py-3 rounded-xl mb-1 text-sm font-medium"
               style="color: #6B7280; text-decoration: none;"
               (click)="mobileMenuOpen.set(false)">
              <div class="nav-icon-wrap flex items-center justify-center rounded-lg"
                   style="width: 32px; height: 32px; background: #F3F4F6;">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">search</mat-icon>
              </div>
              Search Properties
            </a>
            <a routerLink="/borrower/applications" routerLinkActive="nav-active"
               class="nav-link flex items-center gap-3 px-3 py-3 rounded-xl mb-1 text-sm font-medium"
               style="color: #6B7280; text-decoration: none;"
               (click)="mobileMenuOpen.set(false)">
              <div class="nav-icon-wrap flex items-center justify-center rounded-lg"
                   style="width: 32px; height: 32px; background: #F3F4F6;">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">description</mat-icon>
              </div>
              My Application
            </a>
          }
        </nav>

      </aside>

      <!-- Main content area -->
      <div class="flex-1 main-content flex flex-col" style="min-width: 0;">

        <!-- Mobile-only top bar -->
        <header class="mobile-topbar sticky top-0 z-30 flex items-center justify-between px-4"
                style="height: 56px; background: white; border-bottom: 1px solid #E5E7EB;
                       box-shadow: 0 1px 4px rgba(0,0,0,0.06);">
          <button class="flex items-center justify-center rounded-xl cursor-pointer"
                  style="width: 40px; height: 40px; background: #F3F4F6; border: none; color: #374151;"
                  (click)="mobileMenuOpen.set(true)">
            <mat-icon style="font-size: 22px; width: 22px; height: 22px;">menu</mat-icon>
          </button>
          <div class="flex items-center gap-2">
            <div class="flex items-center justify-center rounded-lg"
                 style="width: 28px; height: 28px; background-color: #1E3A8A;">
              <mat-icon style="color: #C9A227; font-size: 15px; width: 15px; height: 15px;">account_balance</mat-icon>
            </div>
            <span class="text-sm font-bold" style="color: #1E3A8A;">HomeFund</span>
          </div>
          <div class="flex items-center justify-center rounded-full font-bold text-white"
               [style.background-color]="roleBadgeColor"
               style="width: 34px; height: 34px; font-size: 14px;">
            {{ (displayName || 'U').charAt(0).toUpperCase() }}
          </div>
        </header>

        <main class="flex-1 main-padding" style="background-color: #F4F6FA;">
          <router-outlet />
        </main>
      </div>
    </div>

    <style>
      /* ── Desktop (≥768 px): sidebar always visible, top bar hidden ── */
      @media (min-width: 768px) {
        .sidebar {
          transform: translateX(0) !important;
          transition: none;
        }
        .sidebar-close-row { display: none !important; }
        .main-content { margin-left: 256px; }
        .mobile-topbar { display: none !important; }
        .main-padding { padding: 2rem; }
      }

      /* ── Mobile (<768 px): slide-in drawer, top bar visible ── */
      @media (max-width: 767px) {
        .sidebar {
          transform: translateX(-100%);
          transition: transform 0.25s cubic-bezier(0.4, 0, 0.2, 1);
        }
        .sidebar--open { transform: translateX(0) !important; }
        .main-content { margin-left: 0; }
        .main-padding { padding: 1rem; }
      }

      /* ── Shared nav styles ── */
      .nav-link { transition: background-color 0.15s, color 0.15s; }
      .nav-link:hover { background-color: #F9FAFB; color: #111827 !important; }
      .nav-link:hover .nav-icon-wrap { background: #E5E7EB !important; }
      .nav-active {
        background-color: color-mix(in srgb, var(--role-color) 10%, transparent) !important;
        color: var(--role-color) !important;
        font-weight: 600 !important;
      }
      .nav-active .nav-icon-wrap {
        background-color: color-mix(in srgb, var(--role-color) 15%, transparent) !important;
      }
      .nav-active mat-icon { color: var(--role-color) !important; }
      .sign-out-btn:hover { background-color: #FEE2E2 !important; color: #EF4444 !important; }
    </style>
  `,
})
export class ShellComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  mobileMenuOpen = signal(false);

  get role() {
    return this.authService.userRole();
  }

  get displayName() {
    return this.authService.displayName();
  }

  get roleBadgeColor(): string {
    switch (this.role) {
      case 'SELLER':
        return '#2563EB';
      case 'BORROWER':
        return '#059669';
      case 'BANKER':
        return '#7C3AED';
      default:
        return '#6B7280';
    }
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
