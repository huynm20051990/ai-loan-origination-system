import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { PropertyService } from '../../../core/services/property.service';
import { PropertySearchResult } from '../../../core/models/property.models';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';
import { LoadingSpinnerComponent } from '../../../shared/components/loading-spinner/loading-spinner.component';

@Component({
  selector: 'app-property-search',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatProgressBarModule,
    CurrencyFormatPipe,
    LoadingSpinnerComponent,
  ],
  template: `
    <app-loading-spinner [loading]="loading" />

    <div class="max-w-4xl mx-auto">
      <div class="mb-6">
        <h1 class="text-2xl font-bold text-gray-800">Search Properties</h1>
        <p class="text-gray-500">Use natural language to find your perfect home</p>
      </div>

      @if (searchUnavailable) {
        <div class="mb-4 p-4 rounded-lg flex items-start gap-3"
             style="background-color: #FEF3C7; border: 1px solid #F59E0B;">
          <mat-icon style="color: #D97706;">warning</mat-icon>
          <div>
            <p class="font-semibold text-amber-800">Semantic Search Unavailable</p>
            <p class="text-sm text-amber-700">
              The AI-powered search feature is not currently available. Please try again later.
            </p>
          </div>
        </div>
      }

      <!-- Search form -->
      <mat-card class="mb-6">
        <mat-card-content class="p-6">
          <form [formGroup]="searchForm" (ngSubmit)="search()">
            <div class="flex gap-3">
              <mat-form-field appearance="outline" class="flex-1">
                <mat-label>Describe your ideal property</mat-label>
                <input matInput formControlName="query"
                  placeholder="e.g. 3 bedroom single family home near good schools under $500k" />
                <mat-icon matSuffix>search</mat-icon>
              </mat-form-field>

              <mat-form-field appearance="outline" style="width: 120px;">
                <mat-label>Results</mat-label>
                <mat-select formControlName="limit">
                  <mat-option [value]="5">5</mat-option>
                  <mat-option [value]="10">10</mat-option>
                  <mat-option [value]="25">25</mat-option>
                  <mat-option [value]="50">50</mat-option>
                </mat-select>
              </mat-form-field>

              <button mat-raised-button color="primary" type="submit"
                      [disabled]="searchForm.invalid || loading" style="height: 56px; align-self: flex-start;">
                <mat-icon>search</mat-icon>
                Search
              </button>
            </div>
          </form>
        </mat-card-content>
      </mat-card>

      <!-- Results -->
      @if (hasSearched && results.length === 0 && !loading && !searchUnavailable) {
        <div class="text-center py-12 text-gray-400">
          <mat-icon style="font-size: 48px; width: 48px; height: 48px;" class="mb-3">search_off</mat-icon>
          <p class="text-lg">No properties found matching your search</p>
          <p class="text-sm mt-1">Try different keywords or broaden your criteria</p>
        </div>
      }

      @if (results.length > 0) {
        <p class="text-sm text-gray-500 mb-4">Found {{ results.length }} properties</p>
        <div class="grid grid-cols-1 gap-4">
          @for (result of results; track result.property.id) {
            <mat-card class="hover:shadow-md transition-shadow">
              <mat-card-content class="p-5">
                <div class="flex justify-between items-start mb-3">
                  <div>
                    <h3 class="font-semibold text-gray-800">{{ result.property.streetAddress }}</h3>
                    <p class="text-sm text-gray-500">
                      {{ result.property.city }}, {{ result.property.state }} {{ result.property.zipCode }}
                    </p>
                  </div>
                  <span class="text-xl font-bold text-green-700">
                    {{ result.property.askingPrice | currencyFormat }}
                  </span>
                </div>

                <div class="flex gap-4 text-sm text-gray-600 mb-3">
                  <span>
                    <mat-icon class="text-sm" style="vertical-align: middle;">home</mat-icon>
                    {{ formatEnum(result.property.propertyType) }}
                  </span>
                  <span>🛏 {{ result.property.bedrooms }} beds</span>
                  <span>🛁 {{ result.property.bathrooms }} baths</span>
                  <span>📐 {{ result.property.squareFootage }} sq ft</span>
                </div>

                @if (result.snippet) {
                  <p class="text-sm text-gray-600 italic mb-3">{{ result.snippet }}</p>
                }

                <div class="flex items-center gap-2 mb-3">
                  <span class="text-xs text-gray-500">Relevance</span>
                  <mat-progress-bar
                    mode="determinate"
                    [value]="result.relevanceScore * 100"
                    class="flex-1"
                    color="primary"
                  />
                  <span class="text-xs font-semibold text-gray-700">
                    {{ (result.relevanceScore * 100).toFixed(0) }}%
                  </span>
                </div>

                <div class="flex justify-end">
                  <button mat-raised-button color="primary"
                          (click)="applyForLoan(result.property.id)">
                    <mat-icon>description</mat-icon>
                    Apply for Loan
                  </button>
                </div>
              </mat-card-content>
            </mat-card>
          }
        </div>
      }
    </div>
  `,
})
export class PropertySearchComponent {
  private readonly fb = inject(FormBuilder);
  private readonly propertyService = inject(PropertyService);
  private readonly router = inject(Router);

  results: PropertySearchResult[] = [];
  loading = false;
  hasSearched = false;
  searchUnavailable = false;

  searchForm = this.fb.group({
    query: ['', Validators.required],
    limit: [10],
  });

  constructor() {
    this.propertyService.searchUnavailable$.subscribe((unavailable) => {
      this.searchUnavailable = unavailable;
    });
  }

  search(): void {
    if (this.searchForm.invalid) return;
    this.loading = true;
    this.hasSearched = true;
    const query = this.searchForm.value.query!;
    const limit = this.searchForm.value.limit ?? 10;

    this.propertyService.searchProperties(query, limit).subscribe({
      next: (results) => {
        this.results = results;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
      },
    });
  }

  applyForLoan(propertyId: string): void {
    this.router.navigate(['/borrower/applications/new'], {
      queryParams: { propertyId },
    });
  }

  formatEnum(value: string): string {
    return value.replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  }
}
