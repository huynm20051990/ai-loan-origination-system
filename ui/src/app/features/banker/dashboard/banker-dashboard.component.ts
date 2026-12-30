import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../../core/auth/auth.service';

@Component({
  selector: 'app-banker-dashboard',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatIconModule],
  template: `
    <div style="max-width: 680px; width: 100%;">
      <!-- Page header -->
      <div class="mb-8">
        <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Banker Portal</p>
        <h1 class="text-2xl font-bold leading-tight" style="color: #0F2044;">{{ greeting }}, {{ firstName }}</h1>
        <p class="text-sm mt-1" style="color: #6B7280;">Review and approve loan applications</p>
      </div>

      <!-- Stats row -->
      <div class="banker-stats grid gap-4 mb-8">
        <div class="rounded-xl px-5 py-4"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);">
          <div class="flex items-center gap-2 mb-2">
            <div class="w-7 h-7 rounded-lg flex items-center justify-center"
                 style="background-color: rgba(124,58,237,0.1);">
              <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #7C3AED;">pending</mat-icon>
            </div>
            <p class="text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Pending</p>
          </div>
          <p class="text-2xl font-bold" style="color: #0F2044;">—</p>
        </div>
        <div class="rounded-xl px-5 py-4"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);">
          <div class="flex items-center gap-2 mb-2">
            <div class="w-7 h-7 rounded-lg flex items-center justify-center"
                 style="background-color: rgba(5,150,105,0.1);">
              <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #059669;">check_circle</mat-icon>
            </div>
            <p class="text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Approved</p>
          </div>
          <p class="text-2xl font-bold" style="color: #0F2044;">—</p>
        </div>
        <div class="rounded-xl px-5 py-4"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);">
          <div class="flex items-center gap-2 mb-2">
            <div class="w-7 h-7 rounded-lg flex items-center justify-center"
                 style="background-color: rgba(239,68,68,0.1);">
              <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #EF4444;">cancel</mat-icon>
            </div>
            <p class="text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Denied</p>
          </div>
          <p class="text-2xl font-bold" style="color: #0F2044;">—</p>
        </div>
      </div>

      <!-- Info banner -->
      <div class="rounded-xl p-4 mb-6 flex items-start gap-3"
           style="background: rgba(124,58,237,0.05); border: 1px solid rgba(124,58,237,0.18);">
        <mat-icon style="color: #7C3AED; font-size: 18px; width: 18px; height: 18px; margin-top: 1px; flex-shrink: 0;">info</mat-icon>
        <p class="text-sm leading-relaxed" style="color: #374151;">
          Enter an Application ID to load its details. Applications in
          <span class="font-semibold" style="color: #7C3AED;">PENDING_APPROVAL</span>
          status are ready for review.
        </p>
      </div>

      <!-- Lookup form -->
      <div class="rounded-2xl overflow-hidden"
           style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 4px rgba(0,0,0,0.06);">
        <div class="px-6 py-4" style="border-bottom: 1px solid #F3F4F6;">
          <p class="font-semibold" style="color: #0F2044;">Look Up Application</p>
          <p class="text-xs mt-0.5" style="color: #9CA3AF;">Enter the application UUID to load its details</p>
        </div>
        <div class="p-6">
          <form [formGroup]="lookupForm" (ngSubmit)="lookUp()">
            <div class="mb-5">
              <label class="block text-xs font-semibold uppercase tracking-widest mb-2"
                     style="color: #9CA3AF;">Application ID (UUID)</label>
              <div class="relative">
                <input
                  formControlName="applicationId"
                  class="lookup-input w-full px-4 py-3 rounded-xl text-sm"
                  style="border: 1px solid #E5E7EB; background: #F9FAFB; color: #111827; outline: none;"
                  placeholder="e.g. 550e8400-e29b-41d4-a716-446655440000"
                />
                <mat-icon class="absolute right-3"
                          style="top: 50%; transform: translateY(-50%); font-size: 16px; width: 16px; height: 16px; color: #9CA3AF;">
                  search
                </mat-icon>
              </div>
              @if (lookupForm.get('applicationId')?.hasError('required') &&
                   lookupForm.get('applicationId')?.touched) {
                <p class="text-xs mt-1.5" style="color: #EF4444;">Application ID is required</p>
              }
            </div>
            <div class="flex justify-end">
              <button
                type="submit"
                class="flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-semibold cursor-pointer transition-opacity"
                style="background-color: #7C3AED; color: white; border: none; box-shadow: 0 2px 8px rgba(124,58,237,0.25); opacity: 1;"
                [style.opacity]="lookupForm.invalid ? '0.5' : '1'"
                [disabled]="lookupForm.invalid"
              >
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">open_in_new</mat-icon>
                Review Application
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>

    <style>
      .lookup-input:focus {
        border-color: #7C3AED !important;
        background: white !important;
        box-shadow: 0 0 0 3px rgba(124,58,237,0.1);
      }
      .banker-stats { grid-template-columns: 1fr; }
      @media (min-width: 400px) { .banker-stats { grid-template-columns: repeat(3, 1fr); } }
    </style>
  `,
})
export class BankerDashboardComponent {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly authService = inject(AuthService);

  get greeting(): string {
    const hour = new Date().getHours();
    if (hour < 12) return 'Good morning';
    if (hour < 17) return 'Good afternoon';
    return 'Good evening';
  }

  get firstName(): string {
    return this.authService.displayName();
  }

  lookupForm = this.fb.group({
    applicationId: ['', Validators.required],
  });

  lookUp(): void {
    if (this.lookupForm.invalid) return;
    const id = this.lookupForm.value.applicationId?.trim();
    if (id) {
      this.router.navigate(['/banker/applications', id]);
    }
  }
}
