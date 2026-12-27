import { Component, inject, OnInit, DestroyRef } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { MatDialogRef, MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDividerModule } from '@angular/material/divider';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { PropertyService } from '../../../core/services/property.service';
import { AssessmentService } from '../../../core/services/assessment.service';
import { LoanApplicationResponse } from '../../../core/models/loan-application.models';
import { PropertyResponse } from '../../../core/models/property.models';
import { AssessmentResponse } from '../../../core/models/assessment.models';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';

export interface LoanApplicationDialogData {
  application: LoanApplicationResponse;
}

@Component({
  selector: 'app-loan-application-detail-dialog',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatDialogModule,
    MatButtonModule,
    MatIconModule,
    MatDividerModule,
    MatSnackBarModule,
    MatFormFieldModule,
    MatInputModule,
    StatusBadgeComponent,
  ],
  template: `
    <div style="width: 720px; max-width: 95vw;">
      <!-- Dialog header -->
      <div class="flex items-center gap-3 px-6 pt-5 pb-4" style="border-bottom: 1px solid #F3F4F6;">
        <div class="flex-1 min-w-0">
          <p class="text-xs font-semibold uppercase tracking-widest mb-0.5" style="color: #9CA3AF;">Application Review</p>
          <h2 class="text-lg font-bold leading-tight truncate" style="color: #0F2044;">{{ application.applicationNumber }}</h2>
        </div>
        <app-status-badge [status]="application.status" />
        <button class="flex items-center justify-center rounded-lg ml-2 cursor-pointer"
                style="width: 32px; height: 32px; background: none; border: none; color: #9CA3AF;"
                (click)="close()">
          <mat-icon style="font-size: 20px; width: 20px; height: 20px;">close</mat-icon>
        </button>
      </div>

      <!-- Scrollable content -->
      <div style="max-height: calc(90vh - 180px); overflow-y: auto;">

        <!-- Loading skeleton for side data -->
        @if (loadingSideData) {
          <div class="p-6">
            @for (i of [1,2,3,4]; track i) {
              <div class="skeleton-bar mb-3" style="height: 14px; width: 60%;"></div>
            }
          </div>
        }

        @if (!loadingSideData) {

          <!-- APPLICATION INFORMATION -->
          <div class="px-6 pt-5 pb-4">
            <p class="text-xs font-bold uppercase tracking-widest mb-4" style="color: #9CA3AF; letter-spacing: 0.1em;">Application Information</p>
            <div class="grid grid-cols-2 gap-x-8 gap-y-4">
              <div>
                <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Full Name</p>
                <p class="text-sm font-medium" style="color: #111827;">{{ application.fullName }}</p>
              </div>
              <div>
                <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Email</p>
                <p class="text-sm" style="color: #374151;">{{ application.email }}</p>
              </div>
              <div>
                <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Date of Birth</p>
                <p class="text-sm" style="color: #374151;">{{ application.dateOfBirth | date:'mediumDate' }}</p>
              </div>
              <div>
                <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Loan Amount</p>
                <p class="text-sm font-bold" style="color: #0F2044;">\${{ application.loanAmount | number:'1.2-2' }}</p>
              </div>
              @if (application.loanPurpose) {
                <div>
                  <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Loan Purpose</p>
                  <p class="text-sm" style="color: #374151;">{{ application.loanPurpose }}</p>
                </div>
              }
              <div>
                <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Submitted</p>
                <p class="text-sm" style="color: #374151;">{{ application.createdAt | date:'medium' }}</p>
              </div>
            </div>
            @if (application.reason) {
              <div class="mt-4 p-3 rounded-xl" style="background: #FEF2F2; border: 1px solid #FECACA;">
                <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #DC2626;">Decision Reason</p>
                <p class="text-sm" style="color: #991B1B;">{{ application.reason }}</p>
              </div>
            }
          </div>

          <div style="border-top: 1px solid #F3F4F6;"></div>

          <!-- PROPERTY INFORMATION -->
          <div class="px-6 pt-5 pb-4">
            <p class="text-xs font-bold uppercase tracking-widest mb-4" style="color: #9CA3AF; letter-spacing: 0.1em;">Property Information</p>
            @if (property) {
              <div class="grid grid-cols-2 gap-x-8 gap-y-4">
                <div class="col-span-2">
                  <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Address</p>
                  <p class="text-sm font-medium" style="color: #111827;">
                    {{ property.address.street }}, {{ property.address.city }}, {{ property.address.state }} {{ property.address.zip }}
                  </p>
                </div>
                <div>
                  <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Type</p>
                  <p class="text-sm" style="color: #374151;">{{ formatEnum(property.propertyType) }}</p>
                </div>
                <div>
                  <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Usage</p>
                  <p class="text-sm" style="color: #374151;">{{ formatEnum(property.usage) }}</p>
                </div>
                <div>
                  <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Asking Price</p>
                  <p class="text-sm font-bold" style="color: #0F2044;">\${{ property.askingPrice | number:'1.0-0' }}</p>
                </div>
                <div>
                  <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Year Built</p>
                  <p class="text-sm" style="color: #374151;">{{ property.yearBuilt }}</p>
                </div>
                <div>
                  <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Size</p>
                  <p class="text-sm" style="color: #374151;">{{ property.squareFootage | number:'1.0-0' }} sqft · {{ property.bedrooms }}bd / {{ property.bathrooms }}ba</p>
                </div>
                <div>
                  <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Ownership</p>
                  <p class="text-sm" style="color: #374151;">{{ formatEnum(property.ownershipStatus) }}</p>
                </div>
              </div>
            } @else {
              <p class="text-sm" style="color: #9CA3AF;">Property details unavailable</p>
            }
          </div>

          <div style="border-top: 1px solid #F3F4F6;"></div>

          <!-- ASSESSMENT INFORMATION -->
          <div class="px-6 pt-5 pb-4">
            <p class="text-xs font-bold uppercase tracking-widest mb-4" style="color: #9CA3AF; letter-spacing: 0.1em;">Assessment Information</p>
            @if (assessment) {
              <div class="grid grid-cols-2 gap-x-8 gap-y-4">
                <div>
                  <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Status</p>
                  <p class="text-sm font-medium" style="color: #374151;">{{ formatEnum(assessment.status) }}</p>
                </div>
                @if (assessment.llmDecision) {
                  <div>
                    <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">AI Decision</p>
                    <span class="inline-flex items-center gap-1 text-xs font-semibold px-2 py-1 rounded-full"
                          [style.background]="assessment.llmDecision.eligible ? '#D1FAE5' : '#FEE2E2'"
                          [style.color]="assessment.llmDecision.eligible ? '#065F46' : '#991B1B'">
                      <mat-icon style="font-size: 12px; width: 12px; height: 12px;">
                        {{ assessment.llmDecision.eligible ? 'check_circle' : 'cancel' }}
                      </mat-icon>
                      {{ assessment.llmDecision.eligible ? 'Eligible' : 'Not Eligible' }}
                    </span>
                  </div>
                }
                @if (assessment.creditReport) {
                  <div>
                    <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Credit Score</p>
                    <p class="text-sm font-bold" [style.color]="creditScoreColor(assessment.creditReport.creditScore)">
                      {{ assessment.creditReport.creditScore }}
                    </p>
                  </div>
                  <div>
                    <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Total Debt</p>
                    <p class="text-sm" style="color: #374151;">\${{ assessment.creditReport.totalDebt | number:'1.0-0' }}</p>
                  </div>
                  <div>
                    <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Open Accounts</p>
                    <p class="text-sm" style="color: #374151;">{{ assessment.creditReport.openAccounts }}</p>
                  </div>
                }
                @if (assessment.employmentHistory) {
                  <div>
                    <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Employer</p>
                    <p class="text-sm" style="color: #374151;">{{ assessment.employmentHistory.currentEmployer }} · {{ assessment.employmentHistory.yearsEmployed }}yr</p>
                  </div>
                  <div>
                    <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Annual Salary</p>
                    <p class="text-sm font-medium" style="color: #374151;">\${{ assessment.employmentHistory.annualSalary | number:'1.0-0' }}</p>
                  </div>
                }
                @if (assessment.financialData) {
                  <div>
                    <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Monthly Income</p>
                    <p class="text-sm" style="color: #374151;">\${{ assessment.financialData.monthlyIncome | number:'1.0-0' }}</p>
                  </div>
                  <div>
                    <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Monthly Expenses</p>
                    <p class="text-sm" style="color: #374151;">\${{ assessment.financialData.monthlyExpenses | number:'1.0-0' }}</p>
                  </div>
                }
                @if (assessment.eligibilityReason) {
                  <div class="col-span-2">
                    <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Eligibility Reason</p>
                    <p class="text-sm" style="color: #374151;">{{ assessment.eligibilityReason }}</p>
                  </div>
                }
                @if (assessment.llmDecision?.reason) {
                  <div class="col-span-2">
                    <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">AI Reasoning</p>
                    <p class="text-sm leading-relaxed" style="color: #374151;">{{ assessment.llmDecision!.reason }}</p>
                  </div>
                }
              </div>
            } @else {
              <p class="text-sm" style="color: #9CA3AF;">Assessment data unavailable</p>
            }
          </div>

          <!-- DENY FORM (shown only when denyMode is active) -->
          @if (denyMode) {
            <div style="border-top: 1px solid #F3F4F6;"></div>
            <div class="px-6 pt-5 pb-4">
              <p class="text-xs font-bold uppercase tracking-widest mb-4" style="color: #9CA3AF; letter-spacing: 0.1em;">Denial Reason</p>
              <form [formGroup]="denyForm">
                <textarea
                  formControlName="reason"
                  rows="3"
                  class="w-full px-4 py-3 rounded-xl text-sm resize-none"
                  style="border: 1px solid #E5E7EB; background: #F9FAFB; color: #111827; outline: none; width: 100%; box-sizing: border-box;"
                  placeholder="Explain the reason for denying this application..."
                ></textarea>
                @if (denyForm.get('reason')?.hasError('required') && denyForm.get('reason')?.touched) {
                  <p class="text-xs mt-1" style="color: #EF4444;">A reason is required</p>
                }
              </form>
            </div>
          }

        }
      </div>

      <!-- Dialog footer -->
      <div class="flex items-center gap-3 px-6 py-4" style="border-top: 1px solid #F3F4F6;">
        @if (isPending) {
          @if (!denyMode) {
            <div class="flex gap-3 w-full">
              <button class="flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-semibold cursor-pointer"
                      style="background: #059669; color: white; border: none; flex: 1; justify-content: center;"
                      [disabled]="submitting"
                      [style.opacity]="submitting ? '0.6' : '1'"
                      (click)="approve()">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">check_circle</mat-icon>
                {{ submitting ? 'Processing...' : 'Approve' }}
              </button>
              <button class="flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-semibold cursor-pointer"
                      style="background: white; color: #EF4444; border: 1px solid #FECACA; flex: 1; justify-content: center;"
                      [disabled]="submitting"
                      (click)="denyMode = true">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">cancel</mat-icon>
                Deny
              </button>
            </div>
          } @else {
            <button class="px-4 py-2.5 rounded-xl text-sm font-medium cursor-pointer"
                    style="background: #F9FAFB; color: #6B7280; border: 1px solid #E5E7EB;"
                    (click)="denyMode = false; denyForm.reset()">
              Cancel
            </button>
            <button class="flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-semibold cursor-pointer ml-auto"
                    style="background: #EF4444; color: white; border: none;"
                    [disabled]="submitting || denyForm.invalid"
                    [style.opacity]="submitting || denyForm.invalid ? '0.6' : '1'"
                    (click)="confirmDeny()">
              <mat-icon style="font-size: 16px; width: 16px; height: 16px;">cancel</mat-icon>
              {{ submitting ? 'Processing...' : 'Confirm Denial' }}
            </button>
          }
        } @else {
          <div class="flex-1"></div>
          <button class="px-5 py-2.5 rounded-xl text-sm font-medium cursor-pointer"
                  style="background: #F3F4F6; color: #374151; border: none;"
                  (click)="close()">
            Close
          </button>
        }
      </div>
    </div>

    <style>
      .skeleton-bar { background: linear-gradient(90deg, #F3F4F6 25%, #E5E7EB 50%, #F3F4F6 75%); background-size: 200% 100%; animation: shimmer 1.4s infinite; border-radius: 4px; }
      @keyframes shimmer { 0% { background-position: 200% 0; } 100% { background-position: -200% 0; } }
    </style>
  `,
})
export class LoanApplicationDetailDialogComponent implements OnInit {
  private readonly dialogRef = inject(MatDialogRef<LoanApplicationDetailDialogComponent>);
  readonly data: LoanApplicationDialogData = inject(MAT_DIALOG_DATA);
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly propertyService = inject(PropertyService);
  private readonly assessmentService = inject(AssessmentService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  application: LoanApplicationResponse;
  property: PropertyResponse | null = null;
  assessment: AssessmentResponse | null = null;
  loadingSideData = true;
  submitting = false;
  denyMode = false;

  denyForm = this.fb.group({ reason: ['', Validators.required] });

  constructor() {
    this.application = this.data.application;
  }

  get isPending(): boolean {
    return this.application.status.value === 'PENDING_APPROVAL';
  }

  ngOnInit(): void {
    forkJoin({
      property: this.propertyService
        .getProperty(this.application.propertyId)
        .pipe(catchError(() => of(null))),
      assessment: this.assessmentService
        .getAssessmentByApplicationId(this.application.id)
        .pipe(catchError(() => of(null))),
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(({ property, assessment }) => {
        this.property = property;
        this.assessment = assessment;
        this.loadingSideData = false;
      });
  }

  approve(): void {
    this.submitting = true;
    this.loanApplicationService
      .updateStatus(this.application.id, { status: 'APPROVED' })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => {
          this.application = updated;
          this.submitting = false;
          this.snackBar.open('Application approved', 'Close', { duration: 3000 });
          this.dialogRef.close({ refreshed: true });
        },
        error: () => {
          this.submitting = false;
          this.snackBar.open('Failed to approve application', 'Close', { duration: 3000 });
        },
      });
  }

  confirmDeny(): void {
    if (this.denyForm.invalid) {
      this.denyForm.markAllAsTouched();
      return;
    }
    this.submitting = true;
    const reason = this.denyForm.value.reason!;
    this.loanApplicationService
      .updateStatus(this.application.id, { status: 'DENIED', reason })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => {
          this.application = updated;
          this.submitting = false;
          this.denyMode = false;
          this.snackBar.open('Application denied', 'Close', { duration: 3000 });
          this.dialogRef.close({ refreshed: true });
        },
        error: () => {
          this.submitting = false;
          this.snackBar.open('Failed to deny application', 'Close', { duration: 3000 });
        },
      });
  }

  close(): void {
    this.dialogRef.close();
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
