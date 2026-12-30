import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { AuthService } from '../../core/auth/auth.service';

interface RoleCard {
  role: 'SELLER' | 'BORROWER' | 'BANKER';
  icon: string;
  title: string;
  description: string;
  username: string;
  password: string;
  accentColor: string;
}

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, MatIconModule, MatSnackBarModule],
  template: `
    <div class="min-h-screen flex items-center justify-center px-4 py-12"
         style="background-color: #F8F9FB;">

      <div style="width: 100%; max-width: 380px;">

        <!-- Card -->
        <div class="rounded-2xl overflow-hidden"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 4px 24px rgba(0,0,0,0.07);">

          <!-- Card header -->
          <div class="px-6 pt-5 pb-4 flex items-center gap-3" style="border-bottom: 1px solid #F3F4F6;">
            <div class="flex items-center justify-center rounded-xl flex-shrink-0"
                 style="width: 40px; height: 40px; background-color: #1E3A8A; box-shadow: 0 4px 14px rgba(30,58,138,0.25);">
              <mat-icon style="color: #C9A227; font-size: 20px; width: 20px; height: 20px;">account_balance</mat-icon>
            </div>
            <div>
              <p class="text-base font-bold leading-tight" style="color: #1E3A8A; letter-spacing: -0.01em;">HomeFund</p>
              <p class="text-xs font-bold tracking-widest mt-0.5" style="color: #C9A227;">AI PLATFORM</p>
            </div>
          </div>

          <div class="px-6 pt-4 pb-6">

            <!-- Role selector -->
            <div class="mb-5">
<div class="rounded-xl overflow-hidden" style="border: 1px solid #E5E7EB;">
                @for (card of roleCards; track card.role; let last = $last) {
                  <button
                    class="w-full flex items-center gap-3 px-4 py-3 cursor-pointer transition-colors role-row"
                    [style]="selectedRole === card.role
                      ? 'background-color: ' + card.accentColor + '0D; border: none;'
                      : 'background: white; border: none;'"
                    [style.border-bottom]="last ? 'none' : '1px solid #F3F4F6'"
                    (click)="selectRole(card.role)"
                  >
                    <div class="flex items-center justify-center rounded-lg flex-shrink-0"
                         [style]="'width: 34px; height: 34px; background-color: ' + (selectedRole === card.role ? card.accentColor + '18' : '#F3F4F6') + ';'">
                      <mat-icon
                        [style.color]="selectedRole === card.role ? card.accentColor : '#9CA3AF'"
                        style="font-size: 16px; width: 16px; height: 16px;">{{ card.icon }}</mat-icon>
                    </div>
                    <div class="flex-1 min-w-0 text-left">
                      <p class="text-sm font-semibold leading-tight"
                         [style.color]="selectedRole === card.role ? card.accentColor : '#111827'">{{ card.title }}</p>
                      <p class="text-xs truncate mt-0.5" style="color: #6B7280;">{{ card.description }}</p>
                    </div>
                    @if (selectedRole === card.role) {
                      <mat-icon [style.color]="card.accentColor"
                                style="font-size: 16px; width: 16px; height: 16px; flex-shrink: 0;">check_circle</mat-icon>
                    }
                  </button>
                }
              </div>
            </div>

            <!-- Demo credentials -->
            @if (currentCard) {
              <div class="rounded-lg mb-5 overflow-hidden" style="border: 1px solid #F3F4F6;">
                <div class="flex items-center justify-between px-3 py-2" style="background-color: #F9FAFB; border-bottom: 1px solid #F3F4F6;">
                  <span class="text-xs" style="color: #9CA3AF;">Username</span>
                  <span class="text-xs font-mono font-medium" style="color: #374151;">{{ currentCard.username }}</span>
                </div>
                <div class="flex items-center justify-between px-3 py-2" style="background-color: #F9FAFB;">
                  <span class="text-xs" style="color: #9CA3AF;">Password</span>
                  <span class="text-sm tracking-widest" style="color: #9CA3AF;">••••••••</span>
                </div>
              </div>
            }

            <!-- CTA -->
            <button
              class="w-full flex items-center justify-center gap-2.5 py-3.5 rounded-xl text-sm font-semibold cursor-pointer"
              [style]="'background-color: ' + (currentCard?.accentColor ?? '#0F2044') + '; color: white; border: none; box-shadow: 0 4px 14px rgba(0,0,0,0.12); opacity: ' + (isLoading ? '0.7' : '1') + ';'"
              [disabled]="isLoading"
              (click)="login()"
            >
              @if (isLoading) {
                <mat-icon style="font-size: 18px; width: 18px; height: 18px; animation: spin 0.8s linear infinite;">refresh</mat-icon>
                Signing in…
              } @else {
                <mat-icon style="font-size: 18px; width: 18px; height: 18px;">login</mat-icon>
                Sign in as {{ currentCard?.title }}
              }
            </button>

          </div>
        </div>

        <!-- Footer -->
        <p class="text-center text-xs mt-6" style="color: #9CA3AF;">
          HomeFund &copy; 2027 &nbsp;·&nbsp; All rights reserved
        </p>

      </div>
    </div>

    <style>
      @keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
      .role-row:hover { filter: brightness(0.97); }
    </style>
  `,
})
export class LoginComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  selectedRole: 'SELLER' | 'BORROWER' | 'BANKER' = 'BORROWER';
  isLoading = false;

  roleCards: RoleCard[] = [
    {
      role: 'SELLER',
      icon: 'home',
      title: 'Seller',
      description: 'Manage and track your property listings.',
      username: 'alice-seller',
      password: 'seller123',
      accentColor: '#2563EB',
    },
    {
      role: 'BORROWER',
      icon: 'person',
      title: 'Borrower',
      description: 'Search properties and apply for a mortgage.',
      username: 'bob-borrower',
      password: 'borrower123',
      accentColor: '#059669',
    },
    {
      role: 'BANKER',
      icon: 'account_balance',
      title: 'Banker',
      description: 'Review and approve loan applications.',
      username: 'carol-banker',
      password: 'banker123',
      accentColor: '#7C3AED',
    },
  ];

  get currentCard(): RoleCard | undefined {
    return this.roleCards.find((c) => c.role === this.selectedRole);
  }

  selectRole(role: 'SELLER' | 'BORROWER' | 'BANKER'): void {
    this.selectedRole = role;
  }

  async login(): Promise<void> {
    const card = this.currentCard;
    if (!card || this.isLoading) return;

    this.isLoading = true;
    try {
      await this.authService.loginWithCredentials(card.username, card.password);
      const role = this.authService.userRole();
      switch (role) {
        case 'SELLER':
          await this.router.navigate(['/seller']);
          break;
        case 'BORROWER':
          await this.router.navigate(['/borrower/search']);
          break;
        case 'BANKER':
          await this.router.navigate(['/banker']);
          break;
        default:
          this.snackBar.open('Unknown role. Please contact support.', 'Close', { duration: 4000 });
      }
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Login failed. Please try again.';
      this.snackBar.open(message, 'Close', {
        duration: 5000,
        panelClass: ['bg-red-600'],
      });
    } finally {
      this.isLoading = false;
    }
  }
}
