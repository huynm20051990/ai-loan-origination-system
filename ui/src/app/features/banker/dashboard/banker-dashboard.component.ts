import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

@Component({
  selector: 'app-banker-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
  ],
  template: `
    <div class="max-w-2xl mx-auto">
      <div class="mb-8">
        <h1 class="text-2xl font-bold text-gray-800">Banker Dashboard</h1>
        <p class="text-gray-500">Review and approve loan applications</p>
      </div>

      <!-- Info card -->
      <mat-card class="mb-6" style="border-left: 4px solid #9C27B0;">
        <mat-card-content class="p-6">
          <div class="flex items-start gap-4">
            <div class="w-12 h-12 rounded-full flex items-center justify-center"
                 style="background-color: #F3E5F5;">
              <mat-icon style="color: #9C27B0;">info</mat-icon>
            </div>
            <div>
              <h3 class="font-semibold text-gray-800 mb-2">Application Review Queue</h3>
              <p class="text-gray-600 text-sm leading-relaxed">
                To review a loan application, enter its Application ID (UUID) below.
                Applications in <strong>PENDING_APPROVAL</strong> status are ready for
                your review. You can approve or deny each application after examining the
                borrower's details and assessment results.
              </p>
              <div class="mt-3 p-3 rounded bg-purple-50 text-purple-700 text-sm">
                <mat-icon class="text-sm" style="vertical-align: middle; margin-right: 4px;">lightbulb</mat-icon>
                Ask the borrower or assessor for the Application ID, or check your internal queue system.
              </div>
            </div>
          </div>
        </mat-card-content>
      </mat-card>

      <!-- Lookup form -->
      <mat-card>
        <mat-card-header class="p-4">
          <mat-card-title>Look Up Application</mat-card-title>
          <mat-card-subtitle>Enter the application UUID to load its details</mat-card-subtitle>
        </mat-card-header>
        <mat-card-content class="px-6 pb-6">
          <form [formGroup]="lookupForm" (ngSubmit)="lookUp()">
            <mat-form-field appearance="outline" class="w-full mb-4">
              <mat-label>Application ID (UUID)</mat-label>
              <input matInput formControlName="applicationId"
                     placeholder="e.g. 550e8400-e29b-41d4-a716-446655440000" />
              <mat-icon matSuffix>search</mat-icon>
              @if (lookupForm.get('applicationId')?.hasError('required') &&
                   lookupForm.get('applicationId')?.touched) {
                <mat-error>Application ID is required</mat-error>
              }
            </mat-form-field>
            <div class="flex justify-end">
              <button mat-raised-button color="primary" type="submit"
                      [disabled]="lookupForm.invalid">
                <mat-icon>open_in_new</mat-icon>
                Review Application
              </button>
            </div>
          </form>
        </mat-card-content>
      </mat-card>
    </div>
  `,
})
export class BankerDashboardComponent {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);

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
