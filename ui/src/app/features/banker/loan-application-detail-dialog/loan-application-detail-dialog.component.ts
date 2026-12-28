import { Component, inject, OnInit, DestroyRef, ChangeDetectorRef } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { MatDialogRef, MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { PropertyService } from '../../../core/services/property.service';
import { AssessmentService } from '../../../core/services/assessment.service';
import { LoanApplicationResponse } from '../../../core/models/loan-application.models';
import { PropertyResponse } from '../../../core/models/property.models';
import { AssessmentResponse } from '../../../core/models/assessment.models';

export interface LoanApplicationDialogData {
  application: LoanApplicationResponse;
}

type Tab = 'application' | 'property' | 'assessment';

@Component({
  selector: 'app-loan-application-detail-dialog',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatDialogModule, MatIconModule, MatSnackBarModule],
  template: `
    <div style="width: 480px; max-width: 95vw; font-family: inherit;">

      <!-- Gradient header -->
      <div style="padding: 16px 16px 14px; background: linear-gradient(135deg, #1E3A8A 0%, #2563EB 100%);">
        <div style="display: flex; align-items: flex-start; justify-content: space-between; gap: 8px; margin-bottom: 8px;">
          <div style="flex: 1; min-width: 0;">
            <p style="font-size: 11px; font-weight: 600; color: rgba(255,255,255,0.65); margin: 0 0 2px;">
              {{ application.fullName }} · {{ application.status.displayName }}
            </p>
            <h2 style="font-size: 15px; font-weight: 700; color: white; margin: 0; font-family: monospace; letter-spacing: 0.03em;">
              {{ application.applicationNumber }}
            </h2>
            <p style="font-size: 11px; color: rgba(255,255,255,0.55); margin: 2px 0 0;">
              {{ application.createdAt | date:'mediumDate' }}
            </p>
          </div>
          <button (click)="close()"
                  style="width: 26px; height: 26px; border-radius: 6px; background: rgba(255,255,255,0.15); border: none; color: white; cursor: pointer; display: flex; align-items: center; justify-content: center; flex-shrink: 0;">
            <mat-icon style="font-size: 15px; width: 15px; height: 15px;">close</mat-icon>
          </button>
        </div>
        <span style="font-size: 18px; font-weight: 700; color: #86EFAC;">
          \${{ application.loanAmount | number:'1.2-2' }}
        </span>
      </div>

      <!-- Tab bar -->
      <div style="display: flex; border-bottom: 1px solid #F3F4F6; background: white;">
        @for (tab of tabs; track tab.id) {
          <button (click)="activeTab = tab.id"
                  style="flex: 1; display: flex; align-items: center; justify-content: center; gap: 5px; padding: 10px 8px; border: none; font-size: 12px; font-weight: 600; cursor: pointer; transition: all 0.15s; border-bottom: 2px solid transparent;"
                  [style.color]="activeTab === tab.id ? '#2563EB' : '#6B7280'"
                  [style.borderBottomColor]="activeTab === tab.id ? '#2563EB' : 'transparent'"
                  [style.background]="activeTab === tab.id ? '#F0F7FF' : 'white'">
            <mat-icon style="font-size: 14px; width: 14px; height: 14px;">{{ tab.icon }}</mat-icon>
            {{ tab.label }}
          </button>
        }
      </div>

      <!-- Tab content -->
      <div style="max-height: 380px; overflow-y: auto;">

        @if (loadingSideData) {
          <div style="padding: 16px;">
            @for (i of [80, 55, 70, 50, 65]; track i) {
              <div style="height: 11px; border-radius: 4px; margin-bottom: 12px; background: linear-gradient(90deg, #F3F4F6 25%, #E5E7EB 50%, #F3F4F6 75%); background-size: 200% 100%; animation: shimmer 1.4s infinite;"
                   [style.width]="i + '%'">
              </div>
            }
          </div>
        }

        @if (!loadingSideData) {

          <!-- APPLICATION TAB -->
          @if (activeTab === 'application') {
            <div style="padding: 14px 16px;">

              <!-- Stats chips -->
              <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-bottom: 14px;">
                <div style="display: flex; flex-direction: column; align-items: center; padding: 8px; border-radius: 8px; background: #F8FAFF; border: 1px solid #EEF2FF; gap: 2px;">
                  <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #2563EB;">person</mat-icon>
                  <span style="font-size: 12px; font-weight: 700; color: #111827; text-align: center;">{{ application.fullName }}</span>
                  <span style="font-size: 10px; color: #9CA3AF;">Borrower</span>
                </div>
                <div style="display: flex; flex-direction: column; align-items: center; padding: 8px; border-radius: 8px; background: #F0FDF4; border: 1px solid #DCFCE7; gap: 2px;">
                  <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #059669;">attach_money</mat-icon>
                  <span style="font-size: 12px; font-weight: 700; color: #111827;">\${{ application.loanAmount | number:'1.0-0' }}</span>
                  <span style="font-size: 10px; color: #9CA3AF;">Loan Amount</span>
                </div>
              </div>

              <!-- Key details -->
              <div style="display: flex; flex-direction: column; gap: 8px;">
                <div style="display: flex; justify-content: space-between; align-items: center;">
                  <span style="font-size: 11px; color: #9CA3AF;">Email</span>
                  <span style="font-size: 12px; font-weight: 600; color: #374151;">{{ application.email }}</span>
                </div>
                <div style="display: flex; justify-content: space-between; align-items: center;">
                  <span style="font-size: 11px; color: #9CA3AF;">Date of Birth</span>
                  <span style="font-size: 12px; font-weight: 600; color: #374151;">{{ application.dateOfBirth | date:'mediumDate' }}</span>
                </div>
                <div style="display: flex; justify-content: space-between; align-items: center;">
                  <span style="font-size: 11px; color: #9CA3AF;">Status</span>
                  <span style="font-size: 12px; font-weight: 600; color: #374151;">{{ application.status.displayName }}</span>
                </div>
                @if (application.loanPurpose) {
                  <div style="display: flex; justify-content: space-between; align-items: center;">
                    <span style="font-size: 11px; color: #9CA3AF;">Loan Purpose</span>
                    <span style="font-size: 12px; font-weight: 600; color: #374151;">{{ application.loanPurpose }}</span>
                  </div>
                }
                <div style="display: flex; justify-content: space-between; align-items: center;">
                  <span style="font-size: 11px; color: #9CA3AF;">Submitted</span>
                  <span style="font-size: 12px; font-weight: 600; color: #374151;">{{ application.createdAt | date:'mediumDate' }}</span>
                </div>
              </div>

              @if (application.reason) {
                <div style="margin-top: 12px; padding: 10px 12px; border-radius: 8px; background: #FEF2F2; border: 1px solid #FECACA;">
                  <p style="font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.06em; color: #DC2626; margin: 0 0 4px;">Decision Reason</p>
                  <p style="font-size: 12px; color: #991B1B; margin: 0; line-height: 1.5;">{{ application.reason }}</p>
                </div>
              }
            </div>
          }

          <!-- PROPERTY TAB -->
          @if (activeTab === 'property') {
            <div style="padding: 14px 16px;">
              @if (property) {
                <!-- Stats chips -->
                <div style="display: grid; grid-template-columns: repeat(4, 1fr); gap: 6px; margin-bottom: 14px;">
                  <div style="display: flex; flex-direction: column; align-items: center; gap: 2px; padding: 7px 4px; border-radius: 8px; background: #F8FAFF; border: 1px solid #EEF2FF;">
                    <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #2563EB;">bed</mat-icon>
                    <span style="font-size: 12px; font-weight: 700; color: #111827;">{{ property.bedrooms }}</span>
                    <span style="font-size: 10px; color: #9CA3AF;">Beds</span>
                  </div>
                  <div style="display: flex; flex-direction: column; align-items: center; gap: 2px; padding: 7px 4px; border-radius: 8px; background: #F0FDF4; border: 1px solid #DCFCE7;">
                    <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #059669;">bathtub</mat-icon>
                    <span style="font-size: 12px; font-weight: 700; color: #111827;">{{ property.bathrooms }}</span>
                    <span style="font-size: 10px; color: #9CA3AF;">Baths</span>
                  </div>
                  <div style="display: flex; flex-direction: column; align-items: center; gap: 2px; padding: 7px 4px; border-radius: 8px; background: #FFF7ED; border: 1px solid #FED7AA;">
                    <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #EA580C;">straighten</mat-icon>
                    <span style="font-size: 12px; font-weight: 700; color: #111827;">{{ property.squareFootage }}</span>
                    <span style="font-size: 10px; color: #9CA3AF;">sq ft</span>
                  </div>
                  <div style="display: flex; flex-direction: column; align-items: center; gap: 2px; padding: 7px 4px; border-radius: 8px; background: #F5F3FF; border: 1px solid #EDE9FE;">
                    <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #7C3AED;">calendar_today</mat-icon>
                    <span style="font-size: 12px; font-weight: 700; color: #111827;">{{ property.yearBuilt }}</span>
                    <span style="font-size: 10px; color: #9CA3AF;">Built</span>
                  </div>
                </div>

                <!-- Key details -->
                <div style="display: flex; flex-direction: column; gap: 8px;">
                  <div style="display: flex; justify-content: space-between; align-items: center;">
                    <span style="font-size: 11px; color: #9CA3AF;">Address</span>
                    <span style="font-size: 12px; font-weight: 600; color: #374151; text-align: right; max-width: 60%;">{{ property.address.street }}, {{ property.address.city }}, {{ property.address.state }}</span>
                  </div>
                  <div style="display: flex; justify-content: space-between; align-items: center;">
                    <span style="font-size: 11px; color: #9CA3AF;">Asking Price</span>
                    <span style="font-size: 13px; font-weight: 700; color: #059669;">\${{ property.askingPrice | number:'1.0-0' }}</span>
                  </div>
                  <div style="display: flex; justify-content: space-between; align-items: center;">
                    <span style="font-size: 11px; color: #9CA3AF;">Type</span>
                    <span style="font-size: 12px; font-weight: 600; color: #374151;">{{ formatEnum(property.propertyType) }}</span>
                  </div>
                  <div style="display: flex; justify-content: space-between; align-items: center;">
                    <span style="font-size: 11px; color: #9CA3AF;">Usage</span>
                    <span style="font-size: 12px; font-weight: 600; color: #374151;">{{ formatEnum(property.usage) }}</span>
                  </div>
                  <div style="display: flex; justify-content: space-between; align-items: center;">
                    <span style="font-size: 11px; color: #9CA3AF;">Ownership</span>
                    <span style="font-size: 12px; font-weight: 600; color: #374151;">{{ formatEnum(property.ownershipStatus) }}</span>
                  </div>
                </div>
              } @else {
                <div style="display: flex; flex-direction: column; align-items: center; padding: 36px 0; color: #9CA3AF;">
                  <mat-icon style="font-size: 32px; width: 32px; height: 32px; margin-bottom: 8px;">home_work</mat-icon>
                  <p style="font-size: 12px; margin: 0;">Property details unavailable</p>
                </div>
              }
            </div>
          }

          <!-- ASSESSMENT TAB -->
          @if (activeTab === 'assessment') {
            <div style="padding: 14px 16px;">
              @if (assessment) {

                <!-- AI decision banner -->
                @if (assessment.llmDecision) {
                  <div style="display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-radius: 8px; margin-bottom: 14px;"
                       [style.background]="assessment.llmDecision.eligible ? '#F0FDF4' : '#FEF2F2'"
                       [style.border]="'1px solid ' + (assessment.llmDecision.eligible ? '#BBF7D0' : '#FECACA')">
                    <div style="width: 28px; height: 28px; border-radius: 50%; display: flex; align-items: center; justify-content: center; flex-shrink: 0;"
                         [style.background]="assessment.llmDecision.eligible ? '#D1FAE5' : '#FEE2E2'">
                      <mat-icon style="font-size: 16px; width: 16px; height: 16px;"
                                [style.color]="assessment.llmDecision.eligible ? '#065F46' : '#991B1B'">
                        {{ assessment.llmDecision.eligible ? 'check_circle' : 'cancel' }}
                      </mat-icon>
                    </div>
                    <div style="flex: 1; min-width: 0;">
                      <p style="font-size: 11px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.06em; margin: 0 0 2px;"
                         [style.color]="assessment.llmDecision.eligible ? '#065F46' : '#991B1B'">
                        AI: {{ assessment.llmDecision.eligible ? 'Eligible' : 'Not Eligible' }}
                      </p>
                      @if (assessment.llmDecision.reason) {
                        <p style="font-size: 11px; margin: 0; line-height: 1.4; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical;"
                           [style.color]="assessment.llmDecision.eligible ? '#166534' : '#B91C1C'">
                          {{ assessment.llmDecision.reason }}
                        </p>
                      }
                    </div>
                  </div>
                }

                <!-- Stats chips -->
                @if (assessment.creditReport) {
                  <div style="display: grid; grid-template-columns: repeat(3, 1fr); gap: 6px; margin-bottom: 14px;">
                    <div style="display: flex; flex-direction: column; align-items: center; gap: 2px; padding: 8px 4px; border-radius: 8px; background: #F8FAFF; border: 1px solid #EEF2FF;">
                      <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #2563EB;">credit_score</mat-icon>
                      <span style="font-size: 13px; font-weight: 700;" [style.color]="creditScoreColor(assessment.creditReport.creditScore)">
                        {{ assessment.creditReport.creditScore }}
                      </span>
                      <span style="font-size: 10px; color: #9CA3AF;">Credit</span>
                    </div>
                    <div style="display: flex; flex-direction: column; align-items: center; gap: 2px; padding: 8px 4px; border-radius: 8px; background: #FFF7ED; border: 1px solid #FED7AA;">
                      <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #EA580C;">account_balance</mat-icon>
                      <span style="font-size: 11px; font-weight: 700; color: #111827;">\${{ assessment.creditReport.totalDebt | number:'1.0-0' }}</span>
                      <span style="font-size: 10px; color: #9CA3AF;">Total Debt</span>
                    </div>
                    <div style="display: flex; flex-direction: column; align-items: center; gap: 2px; padding: 8px 4px; border-radius: 8px; background: #F5F3FF; border: 1px solid #EDE9FE;">
                      <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #7C3AED;">receipt_long</mat-icon>
                      <span style="font-size: 13px; font-weight: 700; color: #111827;">{{ assessment.creditReport.openAccounts }}</span>
                      <span style="font-size: 10px; color: #9CA3AF;">Accounts</span>
                    </div>
                  </div>
                }

                <!-- Key details -->
                <div style="display: flex; flex-direction: column; gap: 8px;">
                  @if (assessment.employmentHistory) {
                    <div style="display: flex; justify-content: space-between; align-items: center;">
                      <span style="font-size: 11px; color: #9CA3AF;">Employer</span>
                      <span style="font-size: 12px; font-weight: 600; color: #374151;">{{ assessment.employmentHistory.currentEmployer }} · {{ assessment.employmentHistory.yearsEmployed }}yr</span>
                    </div>
                    <div style="display: flex; justify-content: space-between; align-items: center;">
                      <span style="font-size: 11px; color: #9CA3AF;">Annual Salary</span>
                      <span style="font-size: 12px; font-weight: 600; color: #374151;">\${{ assessment.employmentHistory.annualSalary | number:'1.0-0' }}</span>
                    </div>
                  }
                  @if (assessment.financialData) {
                    <div style="display: flex; justify-content: space-between; align-items: center;">
                      <span style="font-size: 11px; color: #9CA3AF;">Monthly Income</span>
                      <span style="font-size: 12px; font-weight: 600; color: #374151;">\${{ assessment.financialData.monthlyIncome | number:'1.0-0' }}</span>
                    </div>
                    <div style="display: flex; justify-content: space-between; align-items: center;">
                      <span style="font-size: 11px; color: #9CA3AF;">Monthly Expenses</span>
                      <span style="font-size: 12px; font-weight: 600; color: #374151;">\${{ assessment.financialData.monthlyExpenses | number:'1.0-0' }}</span>
                    </div>
                  }
                  @if (assessment.eligibilityReason) {
                    <div style="display: flex; justify-content: space-between; align-items: flex-start; gap: 12px;">
                      <span style="font-size: 11px; color: #9CA3AF; flex-shrink: 0;">Eligibility Note</span>
                      <span style="font-size: 12px; font-weight: 600; color: #374151; text-align: right;">{{ assessment.eligibilityReason }}</span>
                    </div>
                  }
                </div>

              } @else {
                <div style="display: flex; flex-direction: column; align-items: center; padding: 36px 0; color: #9CA3AF;">
                  <mat-icon style="font-size: 32px; width: 32px; height: 32px; margin-bottom: 8px;">analytics</mat-icon>
                  <p style="font-size: 12px; font-weight: 600; color: #6B7280; margin: 0 0 2px;">No assessment yet</p>
                  <p style="font-size: 11px; color: #9CA3AF; margin: 0;">Start an assessment from the borrower's applications page.</p>
                </div>
              }
            </div>
          }

        }
      </div>

      <!-- Footer -->
      <div style="padding: 10px 16px; border-top: 1px solid #F3F4F6;">

        @if (isPending && !denyMode) {
          <div style="display: flex; gap: 8px;">
            <button (click)="approve()" [disabled]="submitting"
                    style="flex: 1; display: flex; align-items: center; justify-content: center; gap: 5px; padding: 8px; border-radius: 8px; background: #059669; color: white; border: none; font-size: 12px; font-weight: 600; cursor: pointer;"
                    [style.opacity]="submitting ? '0.6' : '1'">
              <mat-icon style="font-size: 13px; width: 13px; height: 13px;">check_circle</mat-icon>
              {{ submitting ? 'Processing...' : 'Approve' }}
            </button>
            <button (click)="denyMode = true" [disabled]="submitting"
                    style="flex: 1; display: flex; align-items: center; justify-content: center; gap: 5px; padding: 8px; border-radius: 8px; background: #FEF2F2; color: #EF4444; border: 1px solid #FECACA; font-size: 12px; font-weight: 600; cursor: pointer;">
              <mat-icon style="font-size: 13px; width: 13px; height: 13px;">cancel</mat-icon>
              Deny
            </button>
          </div>
        }

        @if (isPending && denyMode) {
          <textarea [formControl]="denyForm.controls.reason" rows="2"
                    placeholder="Reason for denial..."
                    style="width: 100%; padding: 8px 10px; border-radius: 8px; border: 1px solid #E5E7EB; background: #F9FAFB; color: #111827; font-size: 12px; outline: none; resize: none; box-sizing: border-box; font-family: inherit; margin-bottom: 8px;">
          </textarea>
          @if (denyForm.get('reason')?.hasError('required') && denyForm.get('reason')?.touched) {
            <p style="font-size: 11px; color: #EF4444; margin: -4px 0 6px;">A reason is required</p>
          }
          <div style="display: flex; gap: 8px; justify-content: flex-end;">
            <button (click)="denyMode = false; denyForm.reset()"
                    style="padding: 7px 14px; border-radius: 8px; background: white; color: #6B7280; border: 1px solid #E5E7EB; font-size: 12px; font-weight: 500; cursor: pointer;">
              Cancel
            </button>
            <button (click)="confirmDeny()" [disabled]="submitting || denyForm.invalid"
                    style="display: flex; align-items: center; gap: 5px; padding: 7px 14px; border-radius: 8px; background: #EF4444; color: white; border: none; font-size: 12px; font-weight: 600; cursor: pointer;"
                    [style.opacity]="submitting || denyForm.invalid ? '0.6' : '1'">
              <mat-icon style="font-size: 13px; width: 13px; height: 13px;">cancel</mat-icon>
              {{ submitting ? 'Processing...' : 'Confirm Denial' }}
            </button>
          </div>
        }

        @if (!isPending) {
          <div style="display: flex; justify-content: flex-end;">
            <button (click)="close()"
                    style="padding: 7px 16px; border-radius: 8px; background: white; color: #374151; border: 1px solid #E5E7EB; font-size: 12px; font-weight: 500; cursor: pointer;">
              Close
            </button>
          </div>
        }
      </div>
    </div>

    <style>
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
  private readonly cdr = inject(ChangeDetectorRef);

  application: LoanApplicationResponse;
  property: PropertyResponse | null = null;
  assessment: AssessmentResponse | null = null;
  loadingSideData = true;
  submitting = false;
  denyMode = false;
  activeTab: Tab = 'application';

  readonly tabs: { id: Tab; label: string; icon: string }[] = [
    { id: 'application', label: 'Application', icon: 'person' },
    { id: 'property',    label: 'Property',    icon: 'home' },
    { id: 'assessment',  label: 'Assessment',  icon: 'analytics' },
  ];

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
      .subscribe({
        next: ({ property, assessment }) => {
          this.property = property;
          this.assessment = assessment;
          this.loadingSideData = false;
          this.cdr.detectChanges();
        },
        error: () => {
          this.loadingSideData = false;
          this.cdr.detectChanges();
        },
      });
  }

  approve(): void {
    this.submitting = true;
    this.loanApplicationService
      .updateStatus(this.application.id, { status: 'APPROVED' })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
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
        next: () => {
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
