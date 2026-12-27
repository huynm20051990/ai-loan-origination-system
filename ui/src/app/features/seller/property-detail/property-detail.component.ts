import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDividerModule } from '@angular/material/divider';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { PropertyService } from '../../../core/services/property.service';
import { PropertyResponse } from '../../../core/models/property.models';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';
import { LoadingSpinnerComponent } from '../../../shared/components/loading-spinner/loading-spinner.component';
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from '../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-property-detail',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatDividerModule,
    MatDialogModule,
    MatSnackBarModule,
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
          <h1 class="text-2xl font-bold text-gray-800">Property Details</h1>
        </div>
        @if (property) {
          <button mat-stroked-button (click)="edit()">
            <mat-icon>edit</mat-icon>
            Edit
          </button>
          <button mat-stroked-button color="warn" (click)="delete()">
            <mat-icon>delete</mat-icon>
            Delete
          </button>
        }
      </div>

      @if (property) {
        <mat-card>
          <mat-card-header class="p-4">
            <div class="flex items-start gap-3">
              <div class="w-12 h-12 rounded-full bg-blue-100 flex items-center justify-center">
                <mat-icon class="text-blue-600">home</mat-icon>
              </div>
              <div>
                <mat-card-title class="text-xl">{{ property.address.street }}</mat-card-title>
                <mat-card-subtitle>{{ property.address.city }}, {{ property.address.state }} {{ property.address.zip }}</mat-card-subtitle>
              </div>
            </div>
          </mat-card-header>

          <mat-divider />

          <mat-card-content class="p-6">
            <div class="grid grid-cols-2 gap-6">
              <div>
                <h3 class="font-semibold text-gray-500 text-sm uppercase tracking-wider mb-3">Property Info</h3>
                <dl class="space-y-2">
                  <div class="flex justify-between">
                    <dt class="text-gray-500">Type</dt>
                    <dd class="font-medium">{{ formatEnum(property.propertyType) }}</dd>
                  </div>
                  <div class="flex justify-between">
                    <dt class="text-gray-500">Usage</dt>
                    <dd class="font-medium">{{ formatEnum(property.usage) }}</dd>
                  </div>
                  <div class="flex justify-between">
                    <dt class="text-gray-500">Ownership</dt>
                    <dd class="font-medium">{{ formatEnum(property.ownershipStatus) }}</dd>
                  </div>
                  <div class="flex justify-between">
                    <dt class="text-gray-500">Year Built</dt>
                    <dd class="font-medium">{{ property.yearBuilt }}</dd>
                  </div>
                </dl>
              </div>

              <div>
                <h3 class="font-semibold text-gray-500 text-sm uppercase tracking-wider mb-3">Specs & Price</h3>
                <dl class="space-y-2">
                  <div class="flex justify-between">
                    <dt class="text-gray-500">Asking Price</dt>
                    <dd class="font-semibold text-green-700 text-lg">{{ property.askingPrice | currencyFormat }}</dd>
                  </div>
                  <div class="flex justify-between">
                    <dt class="text-gray-500">Square Footage</dt>
                    <dd class="font-medium">{{ property.squareFootage }} sq ft</dd>
                  </div>
                  <div class="flex justify-between">
                    <dt class="text-gray-500">Bedrooms</dt>
                    <dd class="font-medium">{{ property.bedrooms }}</dd>
                  </div>
                  <div class="flex justify-between">
                    <dt class="text-gray-500">Bathrooms</dt>
                    <dd class="font-medium">{{ property.bathrooms }}</dd>
                  </div>
                </dl>
              </div>
            </div>

            @if (property.description) {
              <mat-divider class="my-4" />
              <div>
                <h3 class="font-semibold text-gray-500 text-sm uppercase tracking-wider mb-2">Description</h3>
                <p class="text-gray-700">{{ property.description }}</p>
              </div>
            }

            <mat-divider class="my-4" />
            <div class="flex gap-8 text-sm text-gray-400">
              <span>Listed: {{ property.createdAt | date: 'medium' }}</span>
            </div>
          </mat-card-content>
        </mat-card>
      }
    </div>
  `,
})
export class PropertyDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly propertyService = inject(PropertyService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly cdr = inject(ChangeDetectorRef);

  property: PropertyResponse | null = null;
  loading = false;

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.loading = true;
      this.propertyService.getProperty(id).subscribe({
        next: (p) => {
          this.property = p;
          this.loading = false;
          this.cdr.detectChanges();
        },
        error: () => {
          this.loading = false;
          this.cdr.detectChanges();
          this.snackBar.open('Property not found', 'Close', { duration: 3000 });
          this.router.navigate(['/seller']);
        },
      });
    }
  }

  edit(): void {
    if (this.property) {
      this.router.navigate(['/seller/properties', this.property.propertyId, 'edit']);
    }
  }

  delete(): void {
    if (!this.property) return;
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete Property',
        message: `Are you sure you want to delete "${this.property.address.street}"?`,
        confirmLabel: 'Delete',
        confirmColor: 'warn',
      } as ConfirmDialogData,
    });
    dialogRef.afterClosed().subscribe((confirmed) => {
      if (confirmed && this.property) {
        this.propertyService.deleteProperty(this.property.propertyId).subscribe({
          next: () => {
            this.snackBar.open('Property deleted', 'Close', { duration: 3000 });
            this.router.navigate(['/seller']);
          },
          error: () => {
            this.snackBar.open('Failed to delete property', 'Close', { duration: 3000 });
          },
        });
      }
    });
  }

  goBack(): void {
    this.router.navigate(['/seller']);
  }

  formatEnum(value: string): string {
    return value.replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  }
}
