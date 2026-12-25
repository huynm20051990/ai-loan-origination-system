import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDividerModule } from '@angular/material/divider';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { LoanApplicationResponse } from '../../../core/models/loan-application.models';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';
import { LoadingSpinnerComponent } from '../../../shared/components/loading-spinner/loading-spinner.component';
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from '../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-application-review',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatDividerModule,
    MatDialogModule,
    MatSnackBarModule,
    MatFormFieldModule,
    MatInputModule,
    StatusBadgeComponent,
    CurrencyFormatPipe,
    LoadingSpinnerComponent,
  ],
  template: `
    <app-loading-spinner [loading]="loading" />

    <div class="max-w-3xl mx-auto">
      <div class="flex items-center gap-3 mb-6">
        <button mat-icon-button (click)="goBack()">
          <mat-icon>arrow_back</mat-icon>
        </button>
        <div class="flex-1">
          <h1 class="text-2xl font-bold text-gray-800">Application Review</h1>
          @if (application) {
            <p class="text-gray-500 text-sm font-mono">{{ application.applicationNumber }}</p>
          }
        </div>
        @if (application) {
          <app-status-badge [status]="application.status" />
        }
      </div>

      @if (!loading && !application) {
        <mat-card>
          <mat-card-content class="p-8 flex flex-col items-center text-gray-400">
            <mat-icon style="font-size: 48px; width: 48px; height: 48px;" class="mb-3">
              search_off
            </mat-icon>
            <p class="text-lg">Application not found</p>
            <p class="text-sm mt-1">Please verify the Application ID and try again.</p>
            <button mat-raised-button color="primary" class="mt-4" (click)="goBack()">
              Back to Dashboard
            </button>
          </mat-card-content>
        </mat-card>
      }

      @if (application) {
        <!-- Borrower & Loan Details -->
        <mat-card class="mb-6">
          <mat-card-header class="p-4">
            <mat-card-title>Application Details</mat-card-title>
          </mat-card-header>
          <mat-divider />
          <mat-card-content class="p-6">
            <div class="grid grid-cols-2 gap-4">
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Borrower ID</label>
                <p class="font-mono text-sm mt-1">{{ application.borrowerId }}</p>
              </div>
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Property ID</label>
                <p class="font-mono text-sm mt-1">{{ application.propertyId }}</p>
              </div>
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Loan Amount</label>
                <p class="font-semibold text-green-700 text-xl mt-1">{{ application.loanAmount | currencyFormat }}</p>
              </div>
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Annual Income</label>
                <p class="font-semibold text-gray-800 mt-1">{{ application.annualIncome | currencyFormat }}</p>
              </div>
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Employment</label>
                <p class="mt-1">{{ formatEnum(application.employmentStatus) }}</p>
              </div>
              @if (application.creditScore) {
                <div>
                  <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Credit Score</label>
                  <p class="mt-1 font-semibold" [style.color]="creditScoreColor(application.creditScore)">
                    {{ application.creditScore }}
                  </p>
                </div>
              }
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Date of Birth</label>
                <p class="mt-1">{{ application.dateOfBirth }}</p>
              </div>
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Submitted</label>
                <p class="mt-1">{{ application.submittedAt | date: 'medium' }}</p>
              </div>
            </div>

            @if (application.reason) {
              <mat-divider class="my-4" />
              <div class="p-3 rounded-lg bg-red-50 border border-red-200">
                <label class="text-xs uppercase tracking-wider text-red-500 font-semibold">Decision Reason</label>
                <p class="mt-1 text-red-700">{{ application.reason }}</p>
              </div>
            }
          </mat-card-content>
        </mat-card>

        <!-- Decision Actions -->
        @if (canMakeDecision()) {
          <mat-card>
            <mat-card-header class="p-4">
              <mat-card-title>Make Decision</mat-card-title>
              <mat-card-subtitle>Approve or deny this application</mat-card-subtitle>
            </mat-card-header>
            <mat-divider />
            <mat-card-content class="p-6">
              @if (!showDenyForm) {
                <div class="flex gap-4">
                  <button
                    mat-raised-button
                    color="primary"
                    class="flex-1"
                    [disabled]="submitting"
                    (click)="approve()"
                  >
                    <mat-icon>check_circle</mat-icon>
                    Approve Application
                  </button>
                  <button
                    mat-stroked-button
                    color="warn"
                    class="flex-1"
                    [disabled]="submitting"
                    (click)="showDenyForm = true"
                  >
                    <mat-icon>cancel</mat-icon>
                    Deny Application
                  </button>
                </div>
              } @else {
                <form [formGroup]="denyForm" (ngSubmit)="deny()">
                  <mat-form-field appearance="outline" class="w-full mb-4">
                    <mat-label>Reason for Denial (required)</mat-label>
                    <textarea matInput formControlName="reason" rows="3"
                      placeholder="Explain the reason for denying this application..."></textarea>
                    @if (denyForm.get('reason')?.hasError('required') &&
                         denyForm.get('reason')?.touched) {
                      <mat-error>A reason is required when denying an application</mat-error>
                    }
                  </mat-form-field>
                  <div class="flex gap-3 justify-end">
                    <button mat-button type="button" (click)="showDenyForm = false">
                      Cancel
                    </button>
                    <button mat-raised-button color="warn" type="submit"
                            [disabled]="denyForm.invalid || submitting">
                      @if (submitting) {
                        Processing...
                      } @else {
                        Confirm Denial
                      }
                    </button>
                  </div>
                </form>
              }
            </mat-card-content>
          </mat-card>
        } @else {
          <mat-card class="bg-gray-50">
            <mat-card-content class="p-4 flex items-center gap-3 text-gray-500">
              <mat-icon>info</mat-icon>
              <span class="text-sm">
                This application is in <strong>{{ application.status.displayName }}</strong> status
                and is not available for review at this time.
              </span>
            </mat-card-content>
          </mat-card>
        }
      }
    </div>
  `,
})
export class ApplicationReviewComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly fb = inject(FormBuilder);

  application: LoanApplicationResponse | null = null;
  loading = false;
  submitting = false;
  showDenyForm = false;

  denyForm = this.fb.group({
    reason: ['', Validators.required],
  });

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.loading = true;
      this.loanApplicationService.getLoanApplication(id).subscribe({
        next: (app) => {
          this.application = app;
          this.loading = false;
        },
        error: () => {
          this.loading = false;
          this.snackBar.open('Application not found', 'Close', { duration: 3000 });
        },
      });
    }
  }

  canMakeDecision(): boolean {
    return this.application?.status.value === 'PENDING_APPROVAL';
  }

  approve(): void {
    if (!this.application) return;
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Approve Application',
        message: `Are you sure you want to approve application ${this.application.applicationNumber}?`,
        confirmLabel: 'Approve',
        confirmColor: 'primary',
      } as ConfirmDialogData,
    });

    dialogRef.afterClosed().subscribe((confirmed) => {
      if (confirmed && this.application) {
        this.submitting = true;
        this.loanApplicationService
          .updateStatus(this.application.id, { status: 'APPROVED' })
          .subscribe({
            next: (updated) => {
              this.application = updated;
              this.submitting = false;
              this.snackBar.open('Application approved successfully', 'Close', { duration: 3000 });
            },
            error: () => {
              this.submitting = false;
              this.snackBar.open('Failed to approve application', 'Close', { duration: 3000 });
            },
          });
      }
    });
  }

  deny(): void {
    if (this.denyForm.invalid || !this.application) {
      this.denyForm.markAllAsTouched();
      return;
    }

    this.submitting = true;
    const reason = this.denyForm.value.reason!;

    this.loanApplicationService
      .updateStatus(this.application.id, { status: 'DENIED', reason })
      .subscribe({
        next: (updated) => {
          this.application = updated;
          this.submitting = false;
          this.showDenyForm = false;
          this.snackBar.open('Application denied', 'Close', { duration: 3000 });
        },
        error: () => {
          this.submitting = false;
          this.snackBar.open('Failed to deny application', 'Close', { duration: 3000 });
        },
      });
  }

  goBack(): void {
    this.router.navigate(['/banker']);
  }

  formatEnum(value: string): string {
    return value.replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  }

  creditScoreColor(score: number): string {
    if (score >= 750) return '#16a34a';
    if (score >= 670) return '#ca8a04';
    return '#dc2626';
  }
}
