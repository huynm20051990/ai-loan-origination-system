import { Component, inject, OnInit, OnDestroy, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule, AsyncPipe } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Subscription, timer } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { AssessmentService } from '../../../core/services/assessment.service';
import { PropertyService } from '../../../core/services/property.service';
import { LoanApplicationResponse } from '../../../core/models/loan-application.models';
import { AssessmentResponse } from '../../../core/models/assessment.models';
import { PropertyResponse } from '../../../core/models/property.models';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';

const STATUS_ORDER = ['SUBMITTED', 'ASSESSING', 'PENDING_APPROVAL'];
const TERMINAL = ['APPROVED', 'DENIED', 'INELIGIBLE', 'CLOSED'];

interface ProgressStep {
  key: string;
  label: string;
  state: 'completed' | 'active' | 'pending';
  color: string;
}

@Component({
  selector: 'app-loan-application-list',
  standalone: true,
  imports: [
    CommonModule,
    AsyncPipe,
    MatIconModule,
    MatSnackBarModule,
    MatProgressSpinnerModule,
    CurrencyFormatPipe,
    StatusBadgeComponent,
  ],
  template: `
    @if ((applications$ | async); as apps) {

      <!-- Empty state -->
      @if (apps.length === 0) {
        <div class="rounded-2xl text-center py-16" style="background: white; border: 1px solid #E5E7EB;">
          <div class="inline-flex items-center justify-center rounded-2xl mb-4" style="width: 60px; height: 60px; background: #EFF6FF;">
            <mat-icon style="font-size: 30px; width: 30px; height: 30px; color: #2563EB;">description</mat-icon>
          </div>
          <p class="font-semibold text-lg mb-1" style="color: #374151;">No applications yet</p>
          <p class="text-sm mb-5" style="color: #9CA3AF;">Search for a property and click Apply for Loan to get started</p>
          <button type="button" (click)="router.navigate(['/borrower/search'])"
                  style="display: inline-flex; align-items: center; gap: 6px; padding: 10px 20px; border-radius: 10px;
                         background: #2563EB; color: white; border: none; font-size: 14px; font-weight: 600;
                         cursor: pointer; font-family: inherit; box-shadow: 0 2px 8px rgba(37,99,235,0.25);">
            <mat-icon style="font-size: 16px; width: 16px; height: 16px;">search</mat-icon>
            Search Properties
          </button>
        </div>
      }

      <!-- Cards list -->
      @if (apps.length > 0) {
        <div style="display: flex; flex-direction: column; gap: 24px;">
          @for (app of apps; track app.id) {
            <div style="background: white; border-radius: 16px; border: 1px solid #E5E7EB;
                        box-shadow: 0 1px 6px rgba(0,0,0,0.06); overflow: hidden;
                        display: flex; flex-direction: column;">

              <!-- Status colour bar -->
              <div style="height: 5px;" [style.background]="statusColor(app.status.value)"></div>

              <!-- Card body -->
              <div class="card-body" style="display: flex; flex-direction: column; gap: 20px;">

                <!-- ── Header: left identity + right progress ── -->
                <div class="card-header-row" style="display: flex; align-items: flex-start; gap: 16px;">
                  <!-- Left: icon + app number + date + badge -->
                  <div style="display: flex; align-items: center; gap: 12px; flex-shrink: 0;">
                    <div style="display: flex; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 12px; flex-shrink: 0;"
                         [style.background-color]="statusColor(app.status.value) + '18'">
                      <mat-icon style="font-size: 20px; width: 20px; height: 20px;"
                                [style.color]="statusColor(app.status.value)">{{ statusIcon(app.status.value) }}</mat-icon>
                    </div>
                    <div>
                      <p style="font-size: 12px; font-weight: 700; font-family: monospace; color: #6B7280; letter-spacing: 0.05em; margin: 0;">
                        {{ app.applicationNumber }}
                      </p>
                      <p style="font-size: 11px; color: #9CA3AF; margin: 3px 0 6px;">
                        {{ app.createdAt | date:'mediumDate' }}
                      </p>
                      <app-status-badge [status]="app.status" />
                    </div>
                  </div>

                  <!-- Right: progress stepper -->
                  <div style="flex: 1; display: flex; align-items: flex-start; gap: 0; padding-top: 6px;">
                    @for (step of progressSteps(app); track step.key; let last = $last) {
                      <div style="display: flex; flex-direction: column; align-items: center; flex: 1; min-width: 0;">
                        <div style="display: flex; align-items: center; width: 100%;">
                          <div style="flex: 1; height: 2px;"
                               [style.background]="$index === 0 ? 'transparent' : (step.state !== 'pending' ? step.color : '#E5E7EB')"></div>
                          <div style="width: 26px; height: 26px; border-radius: 50%; display: flex; align-items: center; justify-content: center; flex-shrink: 0;"
                               [style.background]="step.state === 'pending' ? '#F3F4F6' : step.color"
                               [style.border]="step.state === 'pending' ? '2px solid #E5E7EB' : 'none'">
                            @if (step.state === 'completed') {
                              <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: white;">check</mat-icon>
                            } @else if (step.state === 'active') {
                              <div style="width: 8px; height: 8px; border-radius: 50%; background: white;"></div>
                            } @else {
                              <div style="width: 7px; height: 7px; border-radius: 50%; background: #D1D5DB;"></div>
                            }
                          </div>
                          <div style="flex: 1; height: 2px;"
                               [style.background]="last ? 'transparent' : (step.state === 'completed' ? step.color : '#E5E7EB')"></div>
                        </div>
                        <p style="font-size: 10px; font-weight: 600; margin: 5px 0 0; text-align: center; white-space: nowrap;"
                           [style.color]="step.state === 'pending' ? '#9CA3AF' : step.color">
                          {{ step.label }}
                        </p>
                      </div>
                    }
                  </div>
                </div>

                <!-- ── Divider ── -->
                <div style="height: 1px; background: #F3F4F6;"></div>

                <!-- ── Applicant info: 3-column grid ── -->
                <div>
                  <p style="font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.08em; color: #9CA3AF; margin: 0 0 12px;">Applicant Information</p>
                  <div class="info-grid" style="display: grid; gap: 14px 24px;">
                    <div>
                      <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 3px;">Full Name</p>
                      <p style="font-size: 13px; font-weight: 600; color: #111827; margin: 0;">{{ app.fullName }}</p>
                    </div>
                    <div>
                      <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 3px;">Email</p>
                      <p style="font-size: 13px; color: #374151; margin: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">{{ app.email }}</p>
                    </div>
                    @if (app.phone) {
                      <div>
                        <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 3px;">Phone</p>
                        <p style="font-size: 13px; color: #374151; margin: 0;">{{ app.phone }}</p>
                      </div>
                    }
                    <div>
                      <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 3px;">Date of Birth</p>
                      <p style="font-size: 13px; color: #374151; margin: 0;">{{ app.dateOfBirth }}</p>
                    </div>
                    <div>
                      <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 3px;">SSN</p>
                      <p style="font-size: 13px; font-family: monospace; color: #374151; margin: 0;">{{ app.ssn }}</p>
                    </div>
                  </div>
                </div>

                <!-- ── Loan details: 3-column grid ── -->
                <div>
                  <p style="font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.08em; color: #9CA3AF; margin: 0 0 12px;">Loan Details</p>
                  <div class="info-grid" style="display: grid; gap: 14px 24px;">
                    <div>
                      <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 3px;">Loan Amount</p>
                      <p style="font-size: 13px; font-weight: 700; color: #059669; margin: 0;">{{ app.loanAmount | currencyFormat }}</p>
                    </div>
                    <div>
                      <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 3px;">Property</p>
                      <button type="button" (click)="openPropertyPopup(app.propertyId)"
                              style="display: inline-flex; align-items: center; gap: 5px; padding: 5px 10px; border-radius: 8px;
                                     background: #EFF6FF; border: 1px solid #BFDBFE; color: #2563EB;
                                     font-size: 12px; font-weight: 600; cursor: pointer; font-family: inherit;">
                        <mat-icon style="font-size: 14px; width: 14px; height: 14px;">home</mat-icon>
                        View Property
                      </button>
                    </div>
                    @if (app.loanPurpose) {
                      <div>
                        <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 3px;">Loan Purpose</p>
                        <p style="font-size: 13px; color: #374151; margin: 0;">{{ app.loanPurpose }}</p>
                      </div>
                    }
                  </div>
                </div>

                <!-- ── Assessment result ── -->
                @if (assessmentMap.get(app.id)) {
                  @let assessment = assessmentMap.get(app.id)!;
                  <div style="border-radius: 12px; padding: 16px 20px; background: #F0FDF4; border: 1px solid #BBF7D0;">
                    <p style="font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.08em; color: #15803D; margin: 0 0 12px;">Assessment Results</p>
                    <div class="assessment-grid" style="display: grid; gap: 12px;">
                      <div>
                        <p style="font-size: 10px; color: #15803D; margin: 0 0 2px;">Status</p>
                        <p style="font-size: 13px; font-weight: 700; color: #15803D; margin: 0;">{{ assessment.status }}</p>
                      </div>
                      @if (assessment.creditReport) {
                        <div>
                          <p style="font-size: 10px; color: #15803D; margin: 0 0 2px;">Credit Score</p>
                          <p style="font-size: 13px; font-weight: 700; color: #15803D; margin: 0;">{{ assessment.creditReport.creditScore }}</p>
                        </div>
                        <div>
                          <p style="font-size: 10px; color: #15803D; margin: 0 0 2px;">Total Debt</p>
                          <p style="font-size: 13px; font-weight: 700; color: #15803D; margin: 0;">\${{ assessment.creditReport.totalDebt | number:'1.0-0' }}</p>
                        </div>
                      }
                      @if (assessment.employmentHistory) {
                        <div>
                          <p style="font-size: 10px; color: #15803D; margin: 0 0 2px;">Annual Salary</p>
                          <p style="font-size: 13px; font-weight: 700; color: #15803D; margin: 0;">\${{ assessment.employmentHistory.annualSalary | number:'1.0-0' }}</p>
                        </div>
                      }
                    </div>
                    @if (assessment.llmDecision?.reason || assessment.eligibilityReason) {
                      <p style="font-size: 12px; color: #166534; margin: 12px 0 0; padding-top: 12px; border-top: 1px solid #BBF7D0; font-style: italic;">"{{ assessment.llmDecision?.reason ?? assessment.eligibilityReason }}"</p>
                    }
                  </div>
                }

                <!-- ── Denial / ineligibility reason ── -->
                @if (app.reason) {
                  <div style="border-radius: 12px; padding: 14px 20px; background: #FEF2F2; border: 1px solid #FECACA;">
                    <p style="font-size: 10px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.08em; color: #DC2626; margin: 0 0 4px;">Decision Reason</p>
                    <p style="font-size: 13px; color: #991B1B; margin: 0;">{{ app.reason }}</p>
                  </div>
                }
              </div>

              <!-- Card footer -->
              <div class="card-footer" style="border-top: 1px solid #F3F4F6; background: #FAFAFA;
                          display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap;">
                <div>
                  @if (pollingIds.has(app.id)) {
                    <div style="display: flex; align-items: center; gap: 6px; color: #2563EB;">
                      <mat-spinner diameter="16"></mat-spinner>
                      <span style="font-size: 12px; font-weight: 500;">Assessment in progress…</span>
                    </div>
                  }
                  @if (startingIds.has(app.id)) {
                    <div style="display: flex; align-items: center; gap: 6px; color: #6B7280;">
                      <mat-spinner diameter="16"></mat-spinner>
                      <span style="font-size: 12px;">Starting assessment…</span>
                    </div>
                  }
                </div>
                <div style="display: flex; gap: 8px; margin-left: auto;">
                  @if (canCancel(app)) {
                    <button type="button" (click)="cancelApplication(app)"
                            [disabled]="startingIds.has(app.id) || pollingIds.has(app.id)"
                            style="display: flex; align-items: center; gap: 5px; padding: 8px 16px; border-radius: 8px;
                                   background: white; border: 1.5px solid #FECACA; color: #DC2626;
                                   font-size: 13px; font-weight: 600; cursor: pointer; font-family: inherit;"
                            [style.opacity]="startingIds.has(app.id) || pollingIds.has(app.id) ? '0.4' : '1'">
                      <mat-icon style="font-size: 15px; width: 15px; height: 15px;">close</mat-icon>
                      Cancel
                    </button>
                  }
                  @if (canStartAssessment(app)) {
                    <button type="button" (click)="startAssessment(app)"
                            [disabled]="startingIds.has(app.id) || pollingIds.has(app.id)"
                            style="display: flex; align-items: center; gap: 5px; padding: 8px 16px; border-radius: 8px;
                                   background: #2563EB; color: white; border: none;
                                   font-size: 13px; font-weight: 600; cursor: pointer; font-family: inherit;
                                   box-shadow: 0 1px 4px rgba(37,99,235,0.3);"
                            [style.opacity]="startingIds.has(app.id) || pollingIds.has(app.id) ? '0.5' : '1'">
                      <mat-icon style="font-size: 15px; width: 15px; height: 15px;">analytics</mat-icon>
                      Start Assessment
                    </button>
                  }
                </div>
              </div>
            </div>
          }
        </div>
      }
    }

    <!-- ── Property popup overlay ── -->
    @if (propertyPopup) {
      <div style="position: fixed; inset: 0; background: rgba(0,0,0,0.45); z-index: 1000;
                  display: flex; align-items: center; justify-content: center; padding: 24px;"
           (click)="closePropertyPopup()">
        <div style="background: white; border-radius: 20px; width: 100%; max-width: 480px;
                    box-shadow: 0 20px 60px rgba(0,0,0,0.25); overflow: hidden;"
             (click)="$event.stopPropagation()">

          @if (propertyPopup.loading) {
            <div style="padding: 48px; display: flex; align-items: center; justify-content: center; gap: 12px; color: #6B7280;">
              <mat-spinner diameter="24"></mat-spinner>
              <span style="font-size: 14px;">Loading property…</span>
            </div>
          }

          @if (propertyPopup.error) {
            <div style="padding: 40px; text-align: center;">
              <mat-icon style="font-size: 36px; width: 36px; height: 36px; color: #DC2626; display: block; margin: 0 auto 12px;">error_outline</mat-icon>
              <p style="font-size: 14px; color: #374151; margin: 0 0 16px;">Could not load property details.</p>
              <button type="button" (click)="closePropertyPopup()"
                      style="padding: 8px 20px; border-radius: 8px; background: #F3F4F6; border: none;
                             font-size: 13px; font-weight: 600; cursor: pointer; font-family: inherit; color: #374151;">
                Close
              </button>
            </div>
          }

          @if (propertyPopup.property) {
            @let p = propertyPopup.property;

            <!-- Popup header -->
            <div style="background: linear-gradient(135deg, #1E3A8A 0%, #2563EB 100%); padding: 20px 24px;">
              <div style="display: flex; align-items: flex-start; justify-content: space-between; gap: 12px;">
                <div style="flex: 1; min-width: 0;">
                  <p style="font-size: 11px; font-weight: 600; color: rgba(255,255,255,0.65); margin: 0 0 4px;">
                    {{ formatEnum(p.propertyType) }} · {{ formatEnum(p.usage) }}
                  </p>
                  <p style="font-size: 17px; font-weight: 700; color: white; margin: 0 0 2px; line-height: 1.3;">
                    {{ p.address.street }}
                  </p>
                  <p style="font-size: 12px; color: rgba(255,255,255,0.65); margin: 0;">
                    {{ p.address.city }}, {{ p.address.state }} {{ p.address.zip }} · {{ p.address.country }}
                  </p>
                </div>
                <button type="button" (click)="closePropertyPopup()"
                        style="display: flex; align-items: center; justify-content: center; width: 28px; height: 28px;
                               border-radius: 8px; background: rgba(255,255,255,0.15); border: none; color: white;
                               cursor: pointer; flex-shrink: 0;">
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px;">close</mat-icon>
                </button>
              </div>
              <p style="font-size: 20px; font-weight: 800; color: #86EFAC; margin: 12px 0 0;">
                {{ p.askingPrice | currencyFormat }}
              </p>
            </div>

            <!-- Popup body -->
            <div style="padding: 20px 24px; display: flex; flex-direction: column; gap: 16px;">

              <!-- Stats -->
              <div style="display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px;">
                <div style="display: flex; flex-direction: column; align-items: center; gap: 4px; padding: 10px 8px; border-radius: 10px; background: #F8FAFF; border: 1px solid #EEF2FF;">
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #2563EB;">bed</mat-icon>
                  <span style="font-size: 15px; font-weight: 700; color: #111827;">{{ p.bedrooms }}</span>
                  <span style="font-size: 10px; color: #9CA3AF;">Beds</span>
                </div>
                <div style="display: flex; flex-direction: column; align-items: center; gap: 4px; padding: 10px 8px; border-radius: 10px; background: #F0FDF4; border: 1px solid #DCFCE7;">
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #059669;">bathtub</mat-icon>
                  <span style="font-size: 15px; font-weight: 700; color: #111827;">{{ p.bathrooms }}</span>
                  <span style="font-size: 10px; color: #9CA3AF;">Baths</span>
                </div>
                <div style="display: flex; flex-direction: column; align-items: center; gap: 4px; padding: 10px 8px; border-radius: 10px; background: #FFF7ED; border: 1px solid #FED7AA;">
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #EA580C;">straighten</mat-icon>
                  <span style="font-size: 15px; font-weight: 700; color: #111827;">{{ p.squareFootage }}</span>
                  <span style="font-size: 10px; color: #9CA3AF;">sq ft</span>
                </div>
                <div style="display: flex; flex-direction: column; align-items: center; gap: 4px; padding: 10px 8px; border-radius: 10px; background: #F5F3FF; border: 1px solid #EDE9FE;">
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #7C3AED;">calendar_today</mat-icon>
                  <span style="font-size: 15px; font-weight: 700; color: #111827;">{{ p.yearBuilt }}</span>
                  <span style="font-size: 10px; color: #9CA3AF;">Built</span>
                </div>
              </div>

              <!-- Details grid -->
              <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 10px 24px; padding: 14px 16px; background: #F9FAFB; border-radius: 10px;">
                <div>
                  <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 2px;">Ownership</p>
                  <p style="font-size: 13px; font-weight: 500; color: #374151; margin: 0;">{{ formatEnum(p.ownershipStatus) }}</p>
                </div>
                <div>
                  <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 2px;">Listed</p>
                  <p style="font-size: 13px; font-weight: 500; color: #374151; margin: 0;">{{ p.createdAt | date:'mediumDate' }}</p>
                </div>
              </div>

              @if (p.description) {
                <div>
                  <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; color: #9CA3AF; margin: 0 0 4px;">Description</p>
                  <p style="font-size: 13px; color: #6B7280; margin: 0; line-height: 1.6;">{{ p.description }}</p>
                </div>
              }
            </div>
          }
        </div>
      </div>
    }

    <style>
      /* ── Card body & footer padding ── */
      .card-body   { padding: 16px; }
      .card-footer { padding: 10px 16px; }
      @media (min-width: 640px) {
        .card-body   { padding: 22px 28px; }
        .card-footer { padding: 12px 28px; }
      }

      /* ── Header row: stack on very small screens ── */
      .card-header-row { flex-wrap: wrap; }

      /* ── Info grids ── */
      .info-grid { grid-template-columns: 1fr 1fr; }
      @media (min-width: 640px) { .info-grid { grid-template-columns: repeat(3, 1fr); } }

      /* ── Assessment grid ── */
      .assessment-grid { grid-template-columns: repeat(2, 1fr); }
      @media (min-width: 640px) { .assessment-grid { grid-template-columns: repeat(4, 1fr); } }
    </style>
  `,
})
export class LoanApplicationListComponent implements OnInit, OnDestroy {
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly assessmentService = inject(AssessmentService);
  private readonly propertyService = inject(PropertyService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly cdr = inject(ChangeDetectorRef);
  readonly router = inject(Router);

  readonly applications$ = this.loanApplicationService.applications$;

  startingIds = new Set<string>();
  assessmentStartedIds = new Set<string>();
  pollingIds = new Set<string>();
  assessmentMap = new Map<string, AssessmentResponse>();
  propertyPopup: { loading: boolean; property: PropertyResponse | null; error: boolean } | null = null;

  private readonly pollSubs = new Map<string, Subscription>();

  progressSteps(app: LoanApplicationResponse): ProgressStep[] {
    const val = app.status.value;
    const isTerminal = TERMINAL.includes(val);
    const currentIdx = STATUS_ORDER.indexOf(val);

    const terminalLabel = val === 'APPROVED' ? 'Approved'
      : val === 'DENIED' ? 'Denied'
      : val === 'INELIGIBLE' ? 'Ineligible'
      : val === 'CLOSED' ? 'Closed'
      : 'Decision';

    const terminalColor = (val === 'APPROVED') ? '#059669'
      : (val === 'DENIED' || val === 'INELIGIBLE') ? '#DC2626'
      : '#6B7280';

    const steps: Array<{ key: string; label: string }> = [
      { key: 'SUBMITTED', label: 'Submitted' },
      { key: 'ASSESSING', label: 'Under Review' },
      { key: 'PENDING_APPROVAL', label: 'Pending Approval' },
      { key: 'TERMINAL', label: terminalLabel },
    ];

    return steps.map((s, i) => {
      const isLast = i === 3;
      let state: 'completed' | 'active' | 'pending';
      if (isLast) {
        state = isTerminal ? 'active' : 'pending';
      } else {
        const stepIdx = STATUS_ORDER.indexOf(s.key);
        if (isTerminal || currentIdx > stepIdx) state = 'completed';
        else if (currentIdx === stepIdx) state = 'active';
        else state = 'pending';
      }
      const color = isLast ? terminalColor : this.statusColor(s.key);
      return { key: s.key, label: s.label, state, color };
    });
  }

  openPropertyPopup(propertyId: string): void {
    this.propertyPopup = { loading: true, property: null, error: false };
    this.cdr.markForCheck();
    this.propertyService.getProperty(propertyId).subscribe({
      next: (p) => {
        this.propertyPopup = { loading: false, property: p, error: false };
        this.cdr.markForCheck();
      },
      error: () => {
        this.propertyPopup = { loading: false, property: null, error: true };
        this.cdr.markForCheck();
      },
    });
  }

  closePropertyPopup(): void {
    this.propertyPopup = null;
  }

  formatEnum(value: string): string {
    return value.replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  }

  canCancel(app: LoanApplicationResponse): boolean {
    return app.status.value === 'SUBMITTED';
  }

  canStartAssessment(app: LoanApplicationResponse): boolean {
    return app.status.value === 'SUBMITTED' && !this.assessmentStartedIds.has(app.id) && !this.startingIds.has(app.id);
  }

  cancelApplication(app: LoanApplicationResponse): void {
    const snackRef = this.snackBar.open(
      `Cancel application ${app.applicationNumber}?`,
      'Confirm',
      { duration: 5000, panelClass: ['cancel-snack'] }
    );
    snackRef.onAction().subscribe(() => {
      this.loanApplicationService.removeApplication(app.id);
      this.snackBar.open('Application removed from your list', undefined, { duration: 2500 });
    });
  }

  startAssessment(app: LoanApplicationResponse): void {
    this.startingIds.add(app.id);
    this.cdr.markForCheck();

    this.assessmentService.startAssessment(app.id).subscribe({
      next: (assessment) => {
        this.startingIds.delete(app.id);
        this.assessmentStartedIds.add(app.id);
        this.assessmentMap.set(app.id, assessment);
        this.pollAssessment(app.id, assessment.id);
        this.cdr.markForCheck();
      },
      error: () => {
        this.startingIds.delete(app.id);
        this.snackBar.open('Failed to start assessment', 'Close', { duration: 3000 });
        this.cdr.markForCheck();
      },
    });
  }

  private pollAssessment(appId: string, assessmentId: string): void {
    this.pollingIds.add(appId);
    this.cdr.markForCheck();

    const sub = timer(0, 3000)
      .pipe(switchMap(() => this.assessmentService.getAssessment(assessmentId)))
      .subscribe({
        next: (assessment) => {
          this.assessmentMap.set(appId, assessment);
          if (['COMPLETED', 'FAILED', 'ERROR'].includes(assessment.status)) {
            this.stopPolling(appId);
            this.loanApplicationService.getLoanApplication(appId).subscribe({
              next: (updated) => {
                this.loanApplicationService.updateApplication(updated);
                this.cdr.markForCheck();
              },
            });
          }
          this.cdr.markForCheck();
        },
        error: () => {
          this.stopPolling(appId);
        },
      });

    this.pollSubs.set(appId, sub);
  }

  private stopPolling(appId: string): void {
    this.pollingIds.delete(appId);
    this.pollSubs.get(appId)?.unsubscribe();
    this.pollSubs.delete(appId);
    this.cdr.markForCheck();
  }

  ngOnInit(): void {
    this.loanApplicationService.loadApplications().subscribe();
  }

  ngOnDestroy(): void {
    this.pollSubs.forEach((sub) => sub.unsubscribe());
    this.pollSubs.clear();
  }

  statusColor(value: string): string {
    const map: Record<string, string> = {
      SUBMITTED: '#2563EB',
      ASSESSING: '#D97706',
      PENDING_APPROVAL: '#7C3AED',
      APPROVED: '#059669',
      DENIED: '#DC2626',
      INELIGIBLE: '#DC2626',
      CLOSED: '#6B7280',
    };
    return map[value] ?? '#6B7280';
  }

  statusIcon(value: string): string {
    const map: Record<string, string> = {
      SUBMITTED: 'hourglass_empty',
      ASSESSING: 'analytics',
      PENDING_APPROVAL: 'rate_review',
      APPROVED: 'check_circle',
      DENIED: 'cancel',
      INELIGIBLE: 'block',
      CLOSED: 'lock',
    };
    return map[value] ?? 'description';
  }
}
