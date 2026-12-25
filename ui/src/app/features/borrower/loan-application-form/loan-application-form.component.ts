import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import {
  ReactiveFormsModule,
  FormBuilder,
  Validators,
  AbstractControl,
  ValidationErrors,
} from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { AuthService } from '../../../core/auth/auth.service';

function ageValidator(control: AbstractControl): ValidationErrors | null {
  if (!control.value) return null;
  const dob = new Date(control.value);
  const today = new Date();
  let age = today.getFullYear() - dob.getFullYear();
  const m = today.getMonth() - dob.getMonth();
  if (m < 0 || (m === 0 && today.getDate() < dob.getDate())) age--;
  return age >= 18 ? null : { underage: true };
}

@Component({
  selector: 'app-loan-application-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatDatepickerModule,
    MatSnackBarModule,
  ],
  template: `
    <div class="max-w-2xl mx-auto">
      <div class="flex items-center gap-3 mb-6">
        <button mat-icon-button (click)="goBack()">
          <mat-icon>arrow_back</mat-icon>
        </button>
        <div>
          <h1 class="text-2xl font-bold text-gray-800">Loan Application</h1>
          <p class="text-gray-500 text-sm">Apply for a mortgage loan</p>
        </div>
      </div>

      <mat-card class="p-6">
        <form [formGroup]="form" (ngSubmit)="onSubmit()">
          <h3 class="text-lg font-semibold mb-4 text-gray-700">Property & Loan Details</h3>

          <div class="grid grid-cols-2 gap-4 mb-6">
            <mat-form-field appearance="outline" class="col-span-2">
              <mat-label>Property ID</mat-label>
              <input matInput formControlName="propertyId" placeholder="Enter property UUID" />
              @if (form.get('propertyId')?.hasError('required') && form.get('propertyId')?.touched) {
                <mat-error>Property ID is required</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline" class="col-span-2">
              <mat-label>Loan Amount ($)</mat-label>
              <input matInput formControlName="loanAmount" placeholder="360000.00" />
              @if (form.get('loanAmount')?.hasError('required') && form.get('loanAmount')?.touched) {
                <mat-error>Loan amount is required</mat-error>
              }
              @if (form.get('loanAmount')?.hasError('pattern') && form.get('loanAmount')?.touched) {
                <mat-error>Enter a valid amount (e.g. 360000.00)</mat-error>
              }
            </mat-form-field>
          </div>

          <h3 class="text-lg font-semibold mb-4 text-gray-700">Personal Information</h3>

          <div class="grid grid-cols-2 gap-4 mb-6">
            <mat-form-field appearance="outline">
              <mat-label>SSN</mat-label>
              <input matInput formControlName="ssn" type="password"
                     placeholder="XXX-XX-XXXX" autocomplete="off" />
              <mat-hint>Format: XXX-XX-XXXX</mat-hint>
              @if (form.get('ssn')?.hasError('required') && form.get('ssn')?.touched) {
                <mat-error>SSN is required</mat-error>
              }
              @if (form.get('ssn')?.hasError('pattern') && form.get('ssn')?.touched) {
                <mat-error>Enter a valid SSN (XXX-XX-XXXX)</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Date of Birth</mat-label>
              <input matInput [matDatepicker]="dobPicker" formControlName="dateOfBirth"
                     placeholder="MM/DD/YYYY" />
              <mat-datepicker-toggle matIconSuffix [for]="dobPicker" />
              <mat-datepicker #dobPicker />
              @if (form.get('dateOfBirth')?.hasError('required') && form.get('dateOfBirth')?.touched) {
                <mat-error>Date of birth is required</mat-error>
              }
              @if (form.get('dateOfBirth')?.hasError('underage') && form.get('dateOfBirth')?.touched) {
                <mat-error>You must be at least 18 years old</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Annual Income ($)</mat-label>
              <input matInput formControlName="annualIncome" placeholder="85000.00" />
              @if (form.get('annualIncome')?.hasError('required') && form.get('annualIncome')?.touched) {
                <mat-error>Annual income is required</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Employment Status</mat-label>
              <mat-select formControlName="employmentStatus">
                <mat-option value="EMPLOYED">Employed</mat-option>
                <mat-option value="SELF_EMPLOYED">Self Employed</mat-option>
                <mat-option value="RETIRED">Retired</mat-option>
                <mat-option value="UNEMPLOYED">Unemployed</mat-option>
              </mat-select>
              @if (form.get('employmentStatus')?.hasError('required') && form.get('employmentStatus')?.touched) {
                <mat-error>Employment status is required</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Credit Score (optional)</mat-label>
              <input matInput type="number" formControlName="creditScore"
                     placeholder="720" min="300" max="850" />
              @if (form.get('creditScore')?.hasError('min') && form.get('creditScore')?.touched) {
                <mat-error>Credit score must be between 300 and 850</mat-error>
              }
              @if (form.get('creditScore')?.hasError('max') && form.get('creditScore')?.touched) {
                <mat-error>Credit score must be between 300 and 850</mat-error>
              }
            </mat-form-field>
          </div>

          <div class="flex gap-3 justify-end">
            <button mat-button type="button" (click)="goBack()">Cancel</button>
            <button mat-raised-button color="primary" type="submit"
                    [disabled]="form.invalid || submitting">
              @if (submitting) {
                Submitting...
              } @else {
                Submit Application
              }
            </button>
          </div>
        </form>
      </mat-card>
    </div>
  `,
})
export class LoanApplicationFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly authService = inject(AuthService);
  private readonly snackBar = inject(MatSnackBar);

  submitting = false;

  form = this.fb.group({
    propertyId: ['', Validators.required],
    loanAmount: ['', [Validators.required, Validators.pattern(/^\d+(\.\d{1,2})?$/)]],
    ssn: [
      '',
      [Validators.required, Validators.pattern(/^\d{3}-\d{2}-\d{4}$/)],
    ],
    dateOfBirth: [null as Date | null, [Validators.required, ageValidator]],
    annualIncome: ['', Validators.required],
    employmentStatus: ['', Validators.required],
    creditScore: [null as number | null, [Validators.min(300), Validators.max(850)]],
  });

  ngOnInit(): void {
    const propertyId = this.route.snapshot.queryParamMap.get('propertyId');
    if (propertyId) {
      this.form.patchValue({ propertyId });
    }
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting = true;
    const v = this.form.value;
    const dob = v.dateOfBirth as Date | null;
    const dobStr = dob ? dob.toISOString().split('T')[0] : '';

    this.loanApplicationService
      .submitLoanApplication({
        borrowerId: this.authService.userId(),
        propertyId: v.propertyId!,
        loanAmount: v.loanAmount!,
        ssn: v.ssn!,
        dateOfBirth: dobStr,
        annualIncome: v.annualIncome!,
        employmentStatus: v.employmentStatus!,
        creditScore: v.creditScore ?? undefined,
      })
      .subscribe({
        next: (app) => {
          this.snackBar.open('Application submitted successfully!', 'Close', { duration: 3000 });
          this.router.navigate(['/borrower/applications', app.id]);
        },
        error: () => {
          this.snackBar.open('Failed to submit application', 'Close', { duration: 3000 });
          this.submitting = false;
        },
      });
  }

  goBack(): void {
    this.router.navigate(['/borrower']);
  }
}
