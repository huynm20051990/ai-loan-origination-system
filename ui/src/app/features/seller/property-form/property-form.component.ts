import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { PropertyService } from '../../../core/services/property.service';
import { AuthService } from '../../../core/auth/auth.service';
import { PropertyType, PropertyUsage, OwnershipStatus } from '../../../core/models/property.models';

const CURRENT_YEAR = new Date().getFullYear();

function maxYearValidator(control: AbstractControl): ValidationErrors | null {
  if (control.value && Number(control.value) > CURRENT_YEAR) {
    return { maxYear: true };
  }
  return null;
}

@Component({
  selector: 'app-property-form',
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
    MatSnackBarModule,
  ],
  template: `
    <div class="max-w-2xl mx-auto">
      <div class="flex items-center gap-3 mb-6">
        <button mat-icon-button (click)="goBack()">
          <mat-icon>arrow_back</mat-icon>
        </button>
        <div>
          <h1 class="text-2xl font-bold text-gray-800">{{ isEditMode ? 'Edit Property' : 'Add New Property' }}</h1>
          <p class="text-gray-500 text-sm">{{ isEditMode ? 'Update property details' : 'List a new property for sale' }}</p>
        </div>
      </div>

      <mat-card class="p-6">
        <form [formGroup]="form" (ngSubmit)="onSubmit()">
          <h3 class="text-lg font-semibold mb-4 text-gray-700">Location</h3>
          <div class="grid grid-cols-1 gap-4 mb-4">
            <mat-form-field appearance="outline">
              <mat-label>Street Address</mat-label>
              <input matInput formControlName="streetAddress" placeholder="123 Main St" />
              @if (form.get('streetAddress')?.hasError('required') && form.get('streetAddress')?.touched) {
                <mat-error>Street address is required</mat-error>
              }
            </mat-form-field>

            <div class="grid grid-cols-3 gap-4">
              <mat-form-field appearance="outline" class="col-span-1">
                <mat-label>City</mat-label>
                <input matInput formControlName="city" />
                @if (form.get('city')?.hasError('required') && form.get('city')?.touched) {
                  <mat-error>Required</mat-error>
                }
              </mat-form-field>
              <mat-form-field appearance="outline" class="col-span-1">
                <mat-label>State</mat-label>
                <input matInput formControlName="state" placeholder="CA" maxlength="2" />
                @if (form.get('state')?.hasError('required') && form.get('state')?.touched) {
                  <mat-error>Required</mat-error>
                }
              </mat-form-field>
              <mat-form-field appearance="outline" class="col-span-1">
                <mat-label>ZIP Code</mat-label>
                <input matInput formControlName="zipCode" placeholder="90210" />
                @if (form.get('zipCode')?.hasError('required') && form.get('zipCode')?.touched) {
                  <mat-error>Required</mat-error>
                }
              </mat-form-field>
            </div>
          </div>

          <h3 class="text-lg font-semibold mb-4 text-gray-700">Property Details</h3>
          <div class="grid grid-cols-2 gap-4 mb-4">
            <mat-form-field appearance="outline">
              <mat-label>Property Type</mat-label>
              <mat-select formControlName="propertyType">
                @for (type of propertyTypes; track type.value) {
                  <mat-option [value]="type.value">{{ type.label }}</mat-option>
                }
              </mat-select>
              @if (form.get('propertyType')?.hasError('required') && form.get('propertyType')?.touched) {
                <mat-error>Required</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Property Usage</mat-label>
              <mat-select formControlName="propertyUsage">
                @for (usage of propertyUsages; track usage.value) {
                  <mat-option [value]="usage.value">{{ usage.label }}</mat-option>
                }
              </mat-select>
              @if (form.get('propertyUsage')?.hasError('required') && form.get('propertyUsage')?.touched) {
                <mat-error>Required</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Ownership Status</mat-label>
              <mat-select formControlName="ownershipStatus">
                @for (status of ownershipStatuses; track status.value) {
                  <mat-option [value]="status.value">{{ status.label }}</mat-option>
                }
              </mat-select>
              @if (form.get('ownershipStatus')?.hasError('required') && form.get('ownershipStatus')?.touched) {
                <mat-error>Required</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Asking Price ($)</mat-label>
              <input matInput formControlName="askingPrice" placeholder="450000.00" />
              @if (form.get('askingPrice')?.hasError('required') && form.get('askingPrice')?.touched) {
                <mat-error>Required</mat-error>
              }
              @if (form.get('askingPrice')?.hasError('pattern') && form.get('askingPrice')?.touched) {
                <mat-error>Enter a valid amount (e.g. 450000.00)</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Square Footage</mat-label>
              <input matInput formControlName="squareFootage" placeholder="2000.00" />
              @if (form.get('squareFootage')?.hasError('required') && form.get('squareFootage')?.touched) {
                <mat-error>Required</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Year Built</mat-label>
              <input matInput type="number" formControlName="yearBuilt" [placeholder]="currentYear.toString()" />
              @if (form.get('yearBuilt')?.hasError('required') && form.get('yearBuilt')?.touched) {
                <mat-error>Required</mat-error>
              }
              @if (form.get('yearBuilt')?.hasError('min') && form.get('yearBuilt')?.touched) {
                <mat-error>Year must be after 1800</mat-error>
              }
              @if (form.get('yearBuilt')?.hasError('maxYear') && form.get('yearBuilt')?.touched) {
                <mat-error>Year cannot be in the future</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Bedrooms</mat-label>
              <input matInput type="number" formControlName="bedrooms" min="0" />
              @if (form.get('bedrooms')?.hasError('required') && form.get('bedrooms')?.touched) {
                <mat-error>Required</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Bathrooms</mat-label>
              <input matInput type="number" formControlName="bathrooms" min="0" step="0.5" />
              @if (form.get('bathrooms')?.hasError('required') && form.get('bathrooms')?.touched) {
                <mat-error>Required</mat-error>
              }
            </mat-form-field>
          </div>

          <mat-form-field appearance="outline" class="w-full mb-4">
            <mat-label>Description (optional)</mat-label>
            <textarea matInput formControlName="description" rows="3"
              placeholder="Describe the property..."></textarea>
          </mat-form-field>

          <div class="flex gap-3 justify-end mt-4">
            <button mat-button type="button" (click)="goBack()">Cancel</button>
            <button mat-raised-button color="primary" type="submit" [disabled]="form.invalid || submitting">
              @if (submitting) {
                Saving...
              } @else {
                {{ isEditMode ? 'Update Property' : 'Add Property' }}
              }
            </button>
          </div>
        </form>
      </mat-card>
    </div>
  `,
})
export class PropertyFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly propertyService = inject(PropertyService);
  private readonly authService = inject(AuthService);
  private readonly snackBar = inject(MatSnackBar);

  isEditMode = false;
  submitting = false;
  propertyId: string | null = null;
  currentYear = CURRENT_YEAR;

  readonly propertyTypes: { value: PropertyType; label: string }[] = [
    { value: 'SINGLE_FAMILY', label: 'Single Family' },
    { value: 'CONDO', label: 'Condo' },
    { value: 'MULTI_FAMILY', label: 'Multi Family' },
    { value: 'COMMERCIAL', label: 'Commercial' },
  ];

  readonly propertyUsages: { value: PropertyUsage; label: string }[] = [
    { value: 'PRIMARY_RESIDENCE', label: 'Primary Residence' },
    { value: 'INVESTMENT', label: 'Investment' },
  ];

  readonly ownershipStatuses: { value: OwnershipStatus; label: string }[] = [
    { value: 'FREE_AND_CLEAR', label: 'Free and Clear' },
    { value: 'MORTGAGED', label: 'Mortgaged' },
    { value: 'INHERITED', label: 'Inherited' },
  ];

  form = this.fb.group({
    streetAddress: ['', Validators.required],
    city: ['', Validators.required],
    state: ['', Validators.required],
    zipCode: ['', Validators.required],
    propertyType: ['', Validators.required],
    propertyUsage: ['', Validators.required],
    ownershipStatus: ['', Validators.required],
    askingPrice: ['', [Validators.required, Validators.pattern(/^\d+(\.\d{1,2})?$/)]],
    squareFootage: ['', Validators.required],
    yearBuilt: [null as number | null, [Validators.required, Validators.min(1800), maxYearValidator]],
    bedrooms: [null as number | null, Validators.required],
    bathrooms: [null as number | null, Validators.required],
    description: [''],
  });

  ngOnInit(): void {
    this.propertyId = this.route.snapshot.paramMap.get('id');
    this.isEditMode = this.propertyId !== null && this.router.url.endsWith('/edit');

    if (this.isEditMode && this.propertyId) {
      this.propertyService.getProperty(this.propertyId).subscribe({
        next: (property) => {
          this.form.patchValue({
            streetAddress: property.streetAddress,
            city: property.city,
            state: property.state,
            zipCode: property.zipCode,
            propertyType: property.propertyType,
            propertyUsage: property.propertyUsage,
            ownershipStatus: property.ownershipStatus,
            askingPrice: property.askingPrice,
            squareFootage: property.squareFootage,
            yearBuilt: property.yearBuilt,
            bedrooms: property.bedrooms,
            bathrooms: property.bathrooms,
            description: property.description ?? '',
          });
        },
        error: () => {
          this.snackBar.open('Failed to load property', 'Close', { duration: 3000 });
          this.router.navigate(['/seller']);
        },
      });
    }
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting = true;
    const sellerId = this.authService.userId();
    const v = this.form.value;

    if (this.isEditMode && this.propertyId) {
      this.propertyService
        .updateProperty(this.propertyId, sellerId, {
          streetAddress: v.streetAddress ?? undefined,
          city: v.city ?? undefined,
          state: v.state ?? undefined,
          zipCode: v.zipCode ?? undefined,
          propertyType: (v.propertyType as PropertyType) ?? undefined,
          propertyUsage: (v.propertyUsage as PropertyUsage) ?? undefined,
          ownershipStatus: (v.ownershipStatus as OwnershipStatus) ?? undefined,
          askingPrice: v.askingPrice ?? undefined,
          squareFootage: v.squareFootage ?? undefined,
          yearBuilt: v.yearBuilt ?? undefined,
          bedrooms: v.bedrooms ?? undefined,
          bathrooms: v.bathrooms ?? undefined,
          description: v.description ?? undefined,
        })
        .subscribe({
          next: () => {
            this.snackBar.open('Property updated successfully', 'Close', { duration: 3000 });
            this.router.navigate(['/seller']);
          },
          error: () => {
            this.snackBar.open('Failed to update property', 'Close', { duration: 3000 });
            this.submitting = false;
          },
        });
    } else {
      this.propertyService
        .addProperty({
          sellerId,
          streetAddress: v.streetAddress!,
          city: v.city!,
          state: v.state!,
          zipCode: v.zipCode!,
          propertyType: v.propertyType as PropertyType,
          propertyUsage: v.propertyUsage as PropertyUsage,
          ownershipStatus: v.ownershipStatus as OwnershipStatus,
          askingPrice: v.askingPrice!,
          squareFootage: v.squareFootage!,
          yearBuilt: v.yearBuilt!,
          bedrooms: v.bedrooms!,
          bathrooms: v.bathrooms!,
          description: v.description || undefined,
        })
        .subscribe({
          next: () => {
            this.snackBar.open('Property added successfully', 'Close', { duration: 3000 });
            this.router.navigate(['/seller']);
          },
          error: () => {
            this.snackBar.open('Failed to add property', 'Close', { duration: 3000 });
            this.submitting = false;
          },
        });
    }
  }

  goBack(): void {
    this.router.navigate(['/seller']);
  }
}
