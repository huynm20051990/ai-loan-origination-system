import { Component, inject, ChangeDetectorRef, signal, computed, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { PropertyService } from '../../../core/services/property.service';
import { PropertyResponse, PropertySearchResult } from '../../../core/models/property.models';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';
import { LoanApplicationService } from '../../../core/services/loan-application.service';

function ageValidator(control: AbstractControl): ValidationErrors | null {
  if (!control.value) return null;
  const dob = new Date(control.value);
  if (isNaN(dob.getTime())) return { invalidDate: true };
  const today = new Date();
  let age = today.getFullYear() - dob.getFullYear();
  const m = today.getMonth() - dob.getMonth();
  if (m < 0 || (m === 0 && today.getDate() < dob.getDate())) age--;
  return age >= 18 ? null : { underage: true };
}

interface DisplayProperty {
  property: PropertyResponse;
  relevanceScore?: number;
  snippet?: string;
}

@Component({
  selector: 'app-property-search',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatIconModule, MatSelectModule, MatSnackBarModule, CurrencyFormatPipe],
  template: `
    <!-- Search unavailable banner -->
    @if (searchUnavailable) {
      <div class="flex items-start gap-3 px-4 py-3 rounded-xl mb-5"
           style="background: #FFF7ED; border: 1px solid #FED7AA;">
        <mat-icon style="font-size: 18px; width: 18px; height: 18px; color: #EA580C; flex-shrink: 0; margin-top: 1px;">warning</mat-icon>
        <div>
          <p class="text-sm font-semibold" style="color: #9A3412;">AI Search Unavailable</p>
          <p class="text-xs mt-0.5" style="color: #C2410C;">The semantic search service is temporarily unavailable. Showing all listings instead.</p>
        </div>
      </div>
    }

    <!-- Search card -->
    <div class="rounded-2xl mb-6 overflow-hidden"
         style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 2px 8px rgba(0,0,0,0.05);">
      <div style="height: 4px; background: linear-gradient(90deg, #2563EB 0%, #60A5FA 100%);"></div>
      <div class="px-6 py-5">
        <form [formGroup]="searchForm" (ngSubmit)="search()">
          <div class="search-row" style="display: flex; flex-wrap: wrap; gap: 10px; align-items: stretch;">
            <div class="search-input-wrap flex-1 relative" style="min-width: 0;">
              <mat-icon style="position: absolute; left: 12px; top: 50%; transform: translateY(-50%);
                               font-size: 18px; width: 18px; height: 18px; color: #9CA3AF; pointer-events: none;">search</mat-icon>
              <input formControlName="query" (keydown.enter)="search()" class="search-input"
                     placeholder="e.g. 3-bedroom single family home near good schools under $500k"
                     style="width: 100%; padding: 11px 36px 11px 40px; border-radius: 10px; border: 1px solid #D1D5DB;
                            background: #FAFAFA; font-size: 14px; color: #111827; outline: none;
                            box-sizing: border-box; font-family: inherit; transition: border-color 0.15s, box-shadow 0.15s;" />
              @if (searchForm.value.query) {
                <button type="button" (click)="clearSearch()"
                        style="position: absolute; right: 10px; top: 50%; transform: translateY(-50%);
                               background: none; border: none; cursor: pointer; padding: 2px; display: flex; align-items: center; border-radius: 50%;">
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #9CA3AF;">close</mat-icon>
                </button>
              }
            </div>
            <div class="search-controls" style="display: flex; gap: 8px; flex-shrink: 0;">
              <div class="relative">
                <select formControlName="size"
                        style="padding: 11px 32px 11px 12px; border-radius: 10px; border: 1px solid #D1D5DB;
                               background: #FAFAFA; font-size: 13px; color: #374151; outline: none;
                               cursor: pointer; appearance: none; font-family: inherit; height: 100%;">
                  <option [value]="5">5 / page</option>
                  <option [value]="10">10 / page</option>
                  <option [value]="25">25 / page</option>
                  <option [value]="50">50 / page</option>
                </select>
                <mat-icon style="position: absolute; right: 8px; top: 50%; transform: translateY(-50%);
                                 font-size: 16px; width: 16px; height: 16px; color: #9CA3AF; pointer-events: none;">expand_more</mat-icon>
              </div>
              <button type="submit" [disabled]="!searchForm.value.query || loading()"
                      style="display: flex; align-items: center; gap: 6px; padding: 11px 20px; border-radius: 10px;
                             background-color: #2563EB; color: white; border: none; font-size: 14px; font-weight: 600;
                             cursor: pointer; white-space: nowrap; font-family: inherit;
                             box-shadow: 0 2px 8px rgba(37,99,235,0.25); transition: opacity 0.15s;"
                      [style.opacity]="!searchForm.value.query || loading() ? '0.55' : '1'">
                @if (loading() && isSearchMode()) {
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px; animation: spin 0.8s linear infinite;">refresh</mat-icon>
                  Searching…
                } @else {
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px;">search</mat-icon>
                  Search
                }
              </button>
            </div>
          </div>
          @if (!searchForm.value.query && !isSearchMode()) {
            <div class="flex flex-wrap gap-2 mt-3">
              <span class="text-xs" style="color: #9CA3AF; padding-top: 2px;">Try:</span>
              @for (hint of exampleQueries; track hint) {
                <button type="button" (click)="applyHint(hint)" class="hint-chip text-xs px-2.5 py-1 rounded-full cursor-pointer"
                        style="background: #EFF6FF; color: #2563EB; border: 1px solid #BFDBFE; font-family: inherit;">{{ hint }}</button>
              }
            </div>
          }
        </form>
      </div>
    </div>

    <!-- Loading skeletons — responsive grid -->
    @if (loading()) {
      <div class="prop-grid" style="display: grid; gap: 16px;">
        @for (i of [1,2,3,4,5]; track i) {
          <div class="rounded-2xl overflow-hidden" style="background: white; border: 1px solid #E5E7EB;">
            <div style="height: 3px; background: #E5E7EB;"></div>
            <div style="padding: 14px;">
              <div style="height: 13px; border-radius: 4px; background: #F3F4F6; width: 55%; margin-bottom: 10px;"></div>
              <div style="display: flex; align-items: center; gap: 8px; margin-bottom: 10px;">
                <div style="width: 32px; height: 32px; border-radius: 8px; background: #F3F4F6; flex-shrink: 0;"></div>
                <div style="display: flex; gap: 6px;">
                  <div style="width: 28px; height: 13px; border-radius: 4px; background: #F3F4F6;"></div>
                  <div style="width: 28px; height: 13px; border-radius: 4px; background: #F3F4F6;"></div>
                  <div style="width: 36px; height: 13px; border-radius: 4px; background: #F3F4F6;"></div>
                </div>
              </div>
              <div style="height: 13px; border-radius: 4px; background: #F3F4F6; width: 85%; margin-bottom: 4px;"></div>
              <div style="height: 11px; border-radius: 4px; background: #F3F4F6; width: 60%; margin-bottom: 10px;"></div>
              <div style="height: 17px; border-radius: 4px; background: #F3F4F6; width: 50%; margin-bottom: 16px;"></div>
              <div style="border-top: 1px solid #F3F4F6; padding-top: 10px; display: flex; gap: 8px;">
                <div style="flex: 1; height: 30px; border-radius: 8px; background: #F3F4F6;"></div>
                <div style="flex: 1; height: 30px; border-radius: 8px; background: #F3F4F6;"></div>
              </div>
            </div>
          </div>
        }
      </div>
    }

    <!-- No results (search mode) -->
    @if (!loading() && isSearchMode() && displayed().length === 0) {
      <div class="rounded-2xl text-center py-14" style="background: white; border: 1px solid #E5E7EB;">
        <div class="inline-flex items-center justify-center rounded-2xl mb-4" style="width: 56px; height: 56px; background: #F3F4F6;">
          <mat-icon style="font-size: 28px; width: 28px; height: 28px; color: #9CA3AF;">search_off</mat-icon>
        </div>
        <p class="font-semibold mb-1" style="color: #374151;">No properties matched your search</p>
        <p class="text-sm mb-4" style="color: #9CA3AF;">Try different keywords or broaden your criteria</p>
        <button type="button" (click)="clearSearch()"
                style="display: inline-flex; align-items: center; gap: 6px; padding: 8px 16px; border-radius: 8px;
                       background: #F3F4F6; border: none; color: #374151; font-size: 13px; font-weight: 600; cursor: pointer; font-family: inherit;">
          <mat-icon style="font-size: 15px; width: 15px; height: 15px;">list</mat-icon>
          Show all listings
        </button>
      </div>
    }

    <!-- Results -->
    @if (!loading() && displayed().length > 0) {
      <!-- Results header -->
      <div class="flex items-center justify-between mb-3">
        <div class="flex items-center gap-2">
          @if (isSearchMode()) {
            <span class="text-xs font-semibold px-2 py-0.5 rounded-full" style="background: #EFF6FF; color: #2563EB;">AI Search</span>
          }
          <p class="text-sm font-medium" style="color: #374151;">
            <span class="font-bold" style="color: #0F2044;">{{ totalElements() }}</span>
            {{ isSearchMode() ? 'results' : 'listings' }}
            @if (!isSearchMode()) {
              <span style="color: #9CA3AF;"> · page {{ currentPage() + 1 }} of {{ totalPages() }}</span>
            }
          </p>
        </div>
        @if (isSearchMode()) {
          <button type="button" (click)="clearSearch()" class="text-xs font-medium flex items-center gap-1 cursor-pointer"
                  style="color: #6B7280; background: none; border: none; font-family: inherit; padding: 0;">
            <mat-icon style="font-size: 13px; width: 13px; height: 13px;">close</mat-icon>
            Clear search
          </button>
        }
      </div>

      <!-- Pagination bar (browse mode only) -->
      @if (!isSearchMode() && totalPages() > 1) {
        <div class="pagination-bar flex flex-wrap items-center gap-3 px-1 mb-4">
          <p class="text-xs" style="color: #9CA3AF; white-space: nowrap;">
            Showing {{ currentPage() * pageSize() + 1 }}–{{ min((currentPage() + 1) * pageSize(), totalElements()) }} of {{ totalElements() }}
          </p>
          <div class="flex items-center gap-1 flex-wrap">
            <button type="button" (click)="goToPage(currentPage() - 1)" [disabled]="currentPage() === 0"
                    class="page-btn" [class.page-btn-disabled]="currentPage() === 0"
                    style="display: flex; align-items: center; justify-content: center; width: 40px; height: 40px;
                           border-radius: 8px; border: 1px solid #E5E7EB; background: white; cursor: pointer;">
              <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #6B7280;">chevron_left</mat-icon>
            </button>
            @for (p of pageNumbers(); track p) {
              @if (p === -1) {
                <span style="padding: 0 4px; color: #9CA3AF; font-size: 13px;">…</span>
              } @else {
                <button type="button" (click)="goToPage(p)"
                        style="display: flex; align-items: center; justify-content: center; width: 40px; height: 40px;
                               border-radius: 8px; border: 1px solid; font-size: 13px; font-weight: 500;
                               cursor: pointer; font-family: inherit; transition: all 0.15s;"
                        [style.background-color]="p === currentPage() ? '#2563EB' : 'white'"
                        [style.color]="p === currentPage() ? 'white' : '#374151'"
                        [style.border-color]="p === currentPage() ? '#2563EB' : '#E5E7EB'">{{ p + 1 }}</button>
              }
            }
            <button type="button" (click)="goToPage(currentPage() + 1)" [disabled]="currentPage() === totalPages() - 1"
                    class="page-btn" [class.page-btn-disabled]="currentPage() === totalPages() - 1"
                    style="display: flex; align-items: center; justify-content: center; width: 40px; height: 40px;
                           border-radius: 8px; border: 1px solid #E5E7EB; background: white; cursor: pointer;">
              <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #6B7280;">chevron_right</mat-icon>
            </button>
          </div>
          <div class="flex items-center gap-2">
            <span class="text-xs" style="color: #9CA3AF;">Go to</span>
            <input type="number" [min]="1" [max]="totalPages()" [value]="currentPage() + 1"
                   (change)="goToPage(+$any($event.target).value - 1)"
                   style="width: 52px; padding: 6px 8px; border-radius: 6px; border: 1px solid #D1D5DB;
                          font-size: 13px; text-align: center; outline: none; font-family: inherit;" />
          </div>
        </div>
      }

      <!-- Responsive card grid -->
      <div class="prop-grid" style="display: grid; gap: 16px;">
        @for (item of displayed(); track item.property.propertyId; let idx = $index) {
          <div class="prop-card rounded-2xl overflow-hidden flex flex-col"
               style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 4px rgba(0,0,0,0.04);
                      transition: box-shadow 0.2s, border-color 0.2s, transform 0.2s;">

            <!-- Coloured top border -->
            <div style="height: 3px;" [style.background]="typeColor(item.property.propertyType)"></div>

            <!-- Card body -->
            <div style="padding: 14px; display: flex; flex-direction: column; flex: 1;">

              <!-- Title row: type name left, Best Match badge right -->
              <div style="display: flex; align-items: center; justify-content: space-between; margin: 0 0 10px;">
                <span style="font-size: 13px; font-weight: 700; letter-spacing: 0.01em;"
                      [style.color]="typeColor(item.property.propertyType)">
                  {{ formatEnum(item.property.propertyType) }}
                </span>
                @if (isSearchMode() && idx === 0) {
                  <span style="font-size: 10px; font-weight: 600; padding: 2px 7px; border-radius: 20px;
                               background: #FEF9C3; color: #A16207;">Best Match</span>
                }
              </div>

              <!-- Icon + spec grid row -->
              <div style="display: flex; align-items: center; gap: 10px; margin: 0 0 10px;">
                <!-- Property type icon (bigger) -->
                <div style="display: flex; align-items: center; justify-content: center; width: 44px; height: 44px;
                            border-radius: 10px; flex-shrink: 0;"
                     [style.background-color]="typeColor(item.property.propertyType) + '15'">
                  <mat-icon style="font-size: 26px; width: 26px; height: 26px;"
                            [style.color]="typeColor(item.property.propertyType)">
                    {{ typeIcon(item.property.propertyType) }}
                  </mat-icon>
                </div>
                <!-- Spec 2x2 grid -->
                <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 4px 10px; flex: 1;">
                  <div style="display: flex; align-items: center; gap: 4px;">
                    <mat-icon style="font-size: 12px; width: 12px; height: 12px; color: #9CA3AF;">bed</mat-icon>
                    <span style="font-size: 11px; font-weight: 500; color: #374151;">{{ item.property.bedrooms }}</span>
                  </div>
                  <div style="display: flex; align-items: center; gap: 4px;">
                    <mat-icon style="font-size: 12px; width: 12px; height: 12px; color: #9CA3AF;">bathtub</mat-icon>
                    <span style="font-size: 11px; font-weight: 500; color: #374151;">{{ item.property.bathrooms }}</span>
                  </div>
                  <div style="display: flex; align-items: center; gap: 4px;">
                    <mat-icon style="font-size: 12px; width: 12px; height: 12px; color: #9CA3AF;">straighten</mat-icon>
                    <span style="font-size: 11px; font-weight: 500; color: #374151;">{{ item.property.squareFootage | number }}</span>
                  </div>
                  @if (item.property.yearBuilt) {
                    <div style="display: flex; align-items: center; gap: 4px;">
                      <mat-icon style="font-size: 12px; width: 12px; height: 12px; color: #9CA3AF;">calendar_today</mat-icon>
                      <span style="font-size: 11px; font-weight: 500; color: #374151;">{{ item.property.yearBuilt }}</span>
                    </div>
                  }
                </div>
              </div>

              <!-- Address -->
              <h3 style="font-weight: 600; font-size: 13px; color: #0F2044; line-height: 1.4; margin: 0 0 2px;
                         display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;">
                {{ item.property.address.street }}
              </h3>
              <p style="font-size: 11px; color: #9CA3AF; margin: 0 0 10px;">
                {{ item.property.address.city }}, {{ item.property.address.state }} {{ item.property.address.zip }}
              </p>

              <!-- Price -->
              <p style="font-size: 17px; font-weight: 700; color: #059669; margin: 0 0 8px;">
                {{ item.property.askingPrice | currencyFormat }}
              </p>

              <!-- AI relevance (search mode) -->
              @if (isSearchMode() && item.relevanceScore !== undefined) {
                <div class="flex items-center gap-2 mb-3">
                  <div class="relative rounded-full overflow-hidden flex-1" style="height: 4px; background: #F3F4F6;">
                    <div class="absolute inset-y-0 left-0 rounded-full"
                         style="background: linear-gradient(90deg, #2563EB, #60A5FA);"
                         [style.width.%]="item.relevanceScore * 100"></div>
                  </div>
                  <span class="text-xs font-semibold flex-shrink-0" style="color: #374151; min-width: 32px; text-align: right;">
                    {{ (item.relevanceScore * 100).toFixed(0) }}%
                  </span>
                </div>
              }

              <!-- Spacer -->
              <div style="flex: 1;"></div>

              <!-- Action buttons -->
              <div style="display: flex; flex-direction: column; gap: 6px; padding-top: 10px; border-top: 1px solid #F3F4F6; margin-top: 12px;">
                <button type="button" (click)="openDetail(item)"
                        style="width: 100%; display: flex; align-items: center; justify-content: center; gap: 4px;
                               padding: 7px 0; border-radius: 8px; background: white; font-size: 12px; font-weight: 600;
                               cursor: pointer; font-family: inherit; transition: background 0.15s, border-color 0.15s;"
                        [style.border]="'1px solid ' + typeColor(item.property.propertyType) + '40'"
                        [style.color]="typeColor(item.property.propertyType)">
                  <mat-icon style="font-size: 13px; width: 13px; height: 13px;">open_in_new</mat-icon>
                  Detail
                </button>
                <button type="button" (click)="applyForLoan(item.property.propertyId)"
                        style="width: 100%; display: flex; align-items: center; justify-content: center; gap: 4px;
                               padding: 7px 0; border-radius: 8px; background-color: #2563EB; color: white;
                               border: none; font-size: 12px; font-weight: 600; cursor: pointer; font-family: inherit;
                               box-shadow: 0 1px 4px rgba(37,99,235,0.3); transition: opacity 0.15s;">
                  <mat-icon style="font-size: 13px; width: 13px; height: 13px;">description</mat-icon>
                  Apply for Loan
                </button>
              </div>
            </div>
          </div>
        }
      </div>
    }

    <!-- Empty state -->
    @if (!loading() && !isSearchMode() && displayed().length === 0) {
      <div class="rounded-2xl text-center py-14" style="background: white; border: 1px solid #E5E7EB;">
        <div class="inline-flex items-center justify-center rounded-2xl mb-4" style="width: 56px; height: 56px; background: #EFF6FF;">
          <mat-icon style="font-size: 28px; width: 28px; height: 28px; color: #2563EB;">home_work</mat-icon>
        </div>
        <p class="font-semibold mb-1" style="color: #374151;">No listings yet</p>
        <p class="text-sm" style="color: #9CA3AF;">Properties will appear here once sellers add them</p>
      </div>
    }

    <!-- ─── Detail Modal ─── -->
    @if (detailItem()) {
      <!-- Backdrop -->
      <div class="modal-backdrop" (click)="closeDetail()"
           style="position: fixed; inset: 0; background: rgba(15,32,68,0.55); backdrop-filter: blur(2px);
                  z-index: 1000; display: flex; align-items: flex-end; justify-content: center; padding: 0;">
        <!-- Panel -->
        <div class="modal-panel detail-panel" (click)="$event.stopPropagation()"
             style="background: white; width: 100%; max-width: 680px;
                    max-height: 92vh; overflow: hidden; display: flex; flex-direction: column;
                    box-shadow: 0 -4px 32px rgba(0,0,0,0.18);">

          <!-- Modal header -->
          <div style="height: 4px;" [style.background]="typeColor(detailItem()!.property.propertyType)"></div>
          <div style="padding: 16px 20px; display: flex; align-items: center; gap: 12px; border-bottom: 1px solid #F3F4F6;">
            <div style="display: flex; align-items: center; justify-content: center; width: 44px; height: 44px; border-radius: 10px; flex-shrink: 0;"
                 [style.background-color]="typeColor(detailItem()!.property.propertyType) + '18'">
              <mat-icon style="font-size: 24px; width: 24px; height: 24px;"
                        [style.color]="typeColor(detailItem()!.property.propertyType)">
                {{ typeIcon(detailItem()!.property.propertyType) }}
              </mat-icon>
            </div>
            <div style="flex: 1; min-width: 0;">
              <div style="display: flex; align-items: center; gap: 6px; margin-bottom: 3px; flex-wrap: wrap;">
                <span style="font-size: 11px; font-weight: 600; padding: 2px 8px; border-radius: 20px;"
                      [style.background-color]="typeColor(detailItem()!.property.propertyType) + '15'"
                      [style.color]="typeColor(detailItem()!.property.propertyType)">
                  {{ formatEnum(detailItem()!.property.propertyType) }}
                </span>
                <span style="font-size: 11px; padding: 2px 8px; border-radius: 20px; font-weight: 500; background: #F3F4F6; color: #6B7280;">
                  {{ formatEnum(detailItem()!.property.usage) }}
                </span>
                <span style="font-size: 11px; padding: 2px 8px; border-radius: 20px; font-weight: 500; background: #F3F4F6; color: #6B7280;">
                  {{ formatEnum(detailItem()!.property.ownershipStatus) }}
                </span>
              </div>
              <p style="font-weight: 700; color: #0F2044; font-size: 15px; margin: 0 0 2px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">
                {{ detailItem()!.property.address.street }}
              </p>
              <p style="font-size: 12px; color: #9CA3AF; margin: 0;">
                {{ detailItem()!.property.address.city }}, {{ detailItem()!.property.address.state }} {{ detailItem()!.property.address.zip }} · {{ detailItem()!.property.address.country }}
              </p>
            </div>
            <div style="text-align: right; flex-shrink: 0;">
              <p style="font-weight: 700; color: #059669; font-size: 18px; margin: 0;">{{ detailItem()!.property.askingPrice | currencyFormat }}</p>
              <p style="font-size: 11px; color: #9CA3AF; margin: 2px 0 0;">asking price</p>
            </div>
            <button type="button" (click)="closeDetail()"
                    style="background: #F3F4F6; border: none; border-radius: 8px; cursor: pointer;
                           width: 30px; height: 30px; display: flex; align-items: center; justify-content: center; flex-shrink: 0;">
              <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #6B7280;">close</mat-icon>
            </button>
          </div>

          <!-- Modal body (scrollable) -->
          <div style="overflow-y: auto; flex: 1; padding: 16px 20px;">

            <!-- Stats + details unified compact grid -->
            <div style="display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; margin-bottom: 14px;">
              <div style="border-radius: 10px; padding: 10px 8px; text-align: center; background: #F9FAFB; border: 1px solid #E5E7EB;">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #2563EB; display: block; margin: 0 auto 3px;">bed</mat-icon>
                <p style="font-weight: 700; color: #0F2044; font-size: 15px; margin: 0 0 1px;">{{ detailItem()!.property.bedrooms }}</p>
                <p style="font-size: 10px; color: #9CA3AF; margin: 0;">Bedrooms</p>
              </div>
              <div style="border-radius: 10px; padding: 10px 8px; text-align: center; background: #F9FAFB; border: 1px solid #E5E7EB;">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #7C3AED; display: block; margin: 0 auto 3px;">bathtub</mat-icon>
                <p style="font-weight: 700; color: #0F2044; font-size: 15px; margin: 0 0 1px;">{{ detailItem()!.property.bathrooms }}</p>
                <p style="font-size: 10px; color: #9CA3AF; margin: 0;">Bathrooms</p>
              </div>
              <div style="border-radius: 10px; padding: 10px 8px; text-align: center; background: #F9FAFB; border: 1px solid #E5E7EB;">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #059669; display: block; margin: 0 auto 3px;">straighten</mat-icon>
                <p style="font-weight: 700; color: #0F2044; font-size: 15px; margin: 0 0 1px;">{{ detailItem()!.property.squareFootage | number }}</p>
                <p style="font-size: 10px; color: #9CA3AF; margin: 0;">Sq Ft</p>
              </div>
              <div style="border-radius: 10px; padding: 10px 8px; text-align: center; background: #F9FAFB; border: 1px solid #E5E7EB;">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #EA580C; display: block; margin: 0 auto 3px;">calendar_today</mat-icon>
                <p style="font-weight: 700; color: #0F2044; font-size: 15px; margin: 0 0 1px;">{{ detailItem()!.property.yearBuilt ?? '—' }}</p>
                <p style="font-size: 10px; color: #9CA3AF; margin: 0;">Year Built</p>
              </div>
            </div>

            <!-- Property details compact row -->
            <div style="display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; margin-bottom: 14px;">
              <div style="display: flex; align-items: center; gap: 8px; border-radius: 10px; padding: 10px 12px; background: #F9FAFB; border: 1px solid #E5E7EB;">
                <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #9CA3AF; flex-shrink: 0;">home_work</mat-icon>
                <div>
                  <p style="font-size: 10px; color: #9CA3AF; margin: 0;">Usage</p>
                  <p style="font-size: 12px; font-weight: 600; color: #374151; margin: 0;">{{ formatEnum(detailItem()!.property.usage) }}</p>
                </div>
              </div>
              <div style="display: flex; align-items: center; gap: 8px; border-radius: 10px; padding: 10px 12px; background: #F9FAFB; border: 1px solid #E5E7EB;">
                <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #9CA3AF; flex-shrink: 0;">lock</mat-icon>
                <div>
                  <p style="font-size: 10px; color: #9CA3AF; margin: 0;">Ownership</p>
                  <p style="font-size: 12px; font-weight: 600; color: #374151; margin: 0;">{{ formatEnum(detailItem()!.property.ownershipStatus) }}</p>
                </div>
              </div>
              <div style="display: flex; align-items: center; gap: 8px; border-radius: 10px; padding: 10px 12px; background: #F9FAFB; border: 1px solid #E5E7EB;">
                <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #9CA3AF; flex-shrink: 0;">attach_money</mat-icon>
                <div>
                  <p style="font-size: 10px; color: #9CA3AF; margin: 0;">Price / Sq Ft</p>
                  <p style="font-size: 12px; font-weight: 600; color: #374151; margin: 0;">
                    {{ detailItem()!.property.squareFootage > 0
                        ? '$' + (detailItem()!.property.askingPrice / detailItem()!.property.squareFootage | number:'1.0-0')
                        : '—' }}
                  </p>
                </div>
              </div>
            </div>

            <!-- AI relevance (search mode) -->
            @if (isSearchMode() && detailItem()!.relevanceScore !== undefined) {
              <div style="margin-bottom: 14px; border-radius: 10px; padding: 10px 14px; background: #EFF6FF; border: 1px solid #BFDBFE;">
                <div style="display: flex; align-items: center; gap: 10px;">
                  <span style="font-size: 11px; font-weight: 600; color: #2563EB; white-space: nowrap;">AI Match</span>
                  <div style="position: relative; border-radius: 20px; overflow: hidden; flex: 1; height: 6px; background: #DBEAFE;">
                    <div style="position: absolute; inset-block: 0; left: 0; border-radius: 20px; background: linear-gradient(90deg, #2563EB, #60A5FA); transition: width 0.4s;"
                         [style.width.%]="detailItem()!.relevanceScore! * 100"></div>
                  </div>
                  <span style="font-weight: 700; color: #2563EB; font-size: 13px; flex-shrink: 0;">
                    {{ (detailItem()!.relevanceScore! * 100).toFixed(0) }}%
                  </span>
                </div>
                @if (detailItem()!.snippet) {
                  <p style="font-size: 12px; margin: 6px 0 0; color: #1D4ED8; font-style: italic;">"{{ detailItem()!.snippet }}"</p>
                }
              </div>
            }

            <!-- Description -->
            @if (detailItem()!.property.description) {
              <div style="margin-bottom: 12px;">
                <p style="font-size: 10px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.08em; color: #9CA3AF; margin: 0 0 6px;">Description</p>
                <p style="font-size: 13px; line-height: 1.6; color: #374151; margin: 0;">{{ detailItem()!.property.description }}</p>
              </div>
            }

            <!-- Listed date -->
            <p style="font-size: 11px; color: #D1D5DB; margin: 0;">
              Listed {{ detailItem()!.property.createdAt | date:'mediumDate' }}
            </p>
          </div>

          <!-- Modal footer -->
          <div style="padding: 12px 20px; display: flex; align-items: center; justify-content: flex-end; border-top: 1px solid #F3F4F6; background: #FAFAFA;">
            <button type="button" (click)="closeDetail()"
                    style="padding: 8px 18px; border-radius: 9px; background: white; border: 1px solid #E5E7EB;
                           font-size: 13px; font-weight: 600; color: #374151; cursor: pointer; font-family: inherit;">
              Close
            </button>
          </div>
        </div>
      </div>
    }

    <!-- ─── Apply for Loan Modal ─── -->
    @if (applyPropertyId()) {
      <div class="modal-backdrop" (click)="closeApplyModal()"
           style="position: fixed; inset: 0; background: rgba(15,32,68,0.55); backdrop-filter: blur(2px);
                  z-index: 1000; display: flex; align-items: flex-end; justify-content: center; padding: 0;">
        <div class="modal-panel apply-panel" (click)="$event.stopPropagation()"
             style="background: white; width: 100%; max-width: 560px;
                    max-height: 92vh; overflow: hidden; display: flex; flex-direction: column;
                    box-shadow: 0 -4px 32px rgba(0,0,0,0.18);">

          <!-- Header -->
          <div style="height: 4px; background: linear-gradient(90deg, #2563EB 0%, #60A5FA 100%);"></div>
          <div style="padding: 16px 20px; display: flex; align-items: center; gap: 12px; border-bottom: 1px solid #F3F4F6;">
            <div style="width: 44px; height: 44px; border-radius: 10px; background: #EFF6FF; display: flex; align-items: center; justify-content: center; flex-shrink: 0;">
              <mat-icon style="font-size: 24px; width: 24px; height: 24px; color: #2563EB;">description</mat-icon>
            </div>
            <div style="flex: 1; min-width: 0;">
              <p style="font-weight: 700; color: #0F2044; font-size: 16px; margin: 0 0 2px;">Loan Application</p>
              @if (applyProperty()) {
                <p style="font-size: 12px; color: #9CA3AF; margin: 0; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">
                  {{ applyProperty()!.property.address.street }}, {{ applyProperty()!.property.address.city }}, {{ applyProperty()!.property.address.state }}
                </p>
              }
            </div>
            <button type="button" (click)="closeApplyModal()"
                    style="background: #F3F4F6; border: none; border-radius: 8px; cursor: pointer;
                           width: 30px; height: 30px; display: flex; align-items: center; justify-content: center; flex-shrink: 0;">
              <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #6B7280;">close</mat-icon>
            </button>
          </div>

          <!-- Body -->
          <div style="overflow-y: auto; flex: 1; padding: 20px;">
            <form [formGroup]="applyForm" (ngSubmit)="submitApplication()">

              <!-- Property info banner -->
              @if (applyProperty()) {
                <div style="display: flex; align-items: center; gap: 12px; padding: 12px 16px; border-radius: 12px; background: #F9FAFB; border: 1px solid #E5E7EB; margin-bottom: 20px;">
                  <div style="width: 36px; height: 36px; border-radius: 8px; display: flex; align-items: center; justify-content: center; flex-shrink: 0;"
                       [style.background-color]="typeColor(applyProperty()!.property.propertyType) + '15'">
                    <mat-icon style="font-size: 20px; width: 20px; height: 20px;" [style.color]="typeColor(applyProperty()!.property.propertyType)">
                      {{ typeIcon(applyProperty()!.property.propertyType) }}
                    </mat-icon>
                  </div>
                  <div style="flex: 1; min-width: 0;">
                    <p style="font-weight: 600; font-size: 13px; color: #0F2044; margin: 0 0 1px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;">
                      {{ applyProperty()!.property.address.street }}
                    </p>
                    <p style="font-size: 11px; color: #9CA3AF; margin: 0;">{{ applyProperty()!.property.address.city }}, {{ applyProperty()!.property.address.state }} · {{ formatEnum(applyProperty()!.property.propertyType) }}</p>
                  </div>
                  <p style="font-weight: 700; color: #059669; font-size: 15px; flex-shrink: 0; margin: 0;">{{ applyProperty()!.property.askingPrice | currencyFormat }}</p>
                </div>
              }

              <!-- Section: Loan Details -->
              <p style="font-size: 11px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.08em; color: #9CA3AF; margin: 0 0 10px;">Loan Details</p>

              <div class="form-grid" style="display: grid; gap: 14px; margin-bottom: 20px;">
                <div>
                  <label style="display: block; font-size: 12px; font-weight: 600; color: #374151; margin-bottom: 5px;">Loan Amount ($) <span style="color: #EF4444;">*</span></label>
                  <input type="text" formControlName="loanAmount" placeholder="e.g. 360000.00" class="apply-input"
                         style="width: 100%; padding: 10px 12px; border-radius: 9px; border: 1.5px solid #D1D5DB; font-size: 14px; color: #111827; outline: none; box-sizing: border-box; font-family: inherit; background: white; transition: border-color 0.15s, box-shadow 0.15s;" />
                  @if (applyForm.get('loanAmount')?.invalid && applyForm.get('loanAmount')?.touched) {
                    <p style="font-size: 11px; color: #EF4444; margin: 4px 0 0;">
                      @if (applyForm.get('loanAmount')?.hasError('required')) { Loan amount is required. }
                      @if (applyForm.get('loanAmount')?.hasError('pattern')) { Enter a valid amount (e.g. 360000.00). }
                    </p>
                  }
                </div>
                <div>
                  <label style="display: block; font-size: 12px; font-weight: 600; color: #374151; margin-bottom: 5px;">Loan Purpose <span style="font-weight: 400; color: #9CA3AF;">(optional)</span></label>
                  <input type="text" formControlName="loanPurpose" placeholder="e.g. Primary residence" class="apply-input"
                         style="width: 100%; padding: 10px 12px; border-radius: 9px; border: 1.5px solid #D1D5DB; font-size: 14px; color: #111827; outline: none; box-sizing: border-box; font-family: inherit; background: white; transition: border-color 0.15s, box-shadow 0.15s;" />
                </div>
              </div>

              <!-- Section: Personal Information -->
              <p style="font-size: 11px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.08em; color: #9CA3AF; margin: 0 0 10px;">Personal Information</p>

              <div class="form-grid" style="display: grid; gap: 14px; margin-bottom: 14px;">
                <div>
                  <label style="display: block; font-size: 12px; font-weight: 600; color: #374151; margin-bottom: 5px;">Full Name <span style="color: #EF4444;">*</span></label>
                  <input type="text" formControlName="fullName" placeholder="e.g. John Smith" class="apply-input"
                         style="width: 100%; padding: 10px 12px; border-radius: 9px; border: 1.5px solid #D1D5DB; font-size: 14px; color: #111827; outline: none; box-sizing: border-box; font-family: inherit; background: white; transition: border-color 0.15s, box-shadow 0.15s;" />
                  @if (applyForm.get('fullName')?.invalid && applyForm.get('fullName')?.touched) {
                    <p style="font-size: 11px; color: #EF4444; margin: 4px 0 0;">Full name is required.</p>
                  }
                </div>
                <div>
                  <label style="display: block; font-size: 12px; font-weight: 600; color: #374151; margin-bottom: 5px;">Email <span style="color: #EF4444;">*</span></label>
                  <input type="email" formControlName="email" placeholder="e.g. john@example.com" class="apply-input"
                         style="width: 100%; padding: 10px 12px; border-radius: 9px; border: 1.5px solid #D1D5DB; font-size: 14px; color: #111827; outline: none; box-sizing: border-box; font-family: inherit; background: white; transition: border-color 0.15s, box-shadow 0.15s;" />
                  @if (applyForm.get('email')?.invalid && applyForm.get('email')?.touched) {
                    <p style="font-size: 11px; color: #EF4444; margin: 4px 0 0;">
                      @if (applyForm.get('email')?.hasError('required')) { Email is required. }
                      @if (applyForm.get('email')?.hasError('email')) { Enter a valid email address. }
                    </p>
                  }
                </div>
                <div>
                  <label style="display: block; font-size: 12px; font-weight: 600; color: #374151; margin-bottom: 5px;">SSN <span style="color: #EF4444;">*</span></label>
                  <input type="password" formControlName="ssn" placeholder="XXX-XX-XXXX" autocomplete="off" class="apply-input"
                         style="width: 100%; padding: 10px 12px; border-radius: 9px; border: 1.5px solid #D1D5DB; font-size: 14px; color: #111827; outline: none; box-sizing: border-box; font-family: inherit; background: white; transition: border-color 0.15s, box-shadow 0.15s;" />
                  @if (applyForm.get('ssn')?.invalid && applyForm.get('ssn')?.touched) {
                    <p style="font-size: 11px; color: #EF4444; margin: 4px 0 0;">
                      @if (applyForm.get('ssn')?.hasError('required')) { SSN is required. }
                      @if (applyForm.get('ssn')?.hasError('pattern')) { Format: XXX-XX-XXXX. }
                    </p>
                  }
                </div>
                <div>
                  <label style="display: block; font-size: 12px; font-weight: 600; color: #374151; margin-bottom: 5px;">Date of Birth <span style="color: #EF4444;">*</span></label>
                  <input type="date" formControlName="dateOfBirth" class="apply-input"
                         style="width: 100%; padding: 10px 12px; border-radius: 9px; border: 1.5px solid #D1D5DB; font-size: 14px; color: #111827; outline: none; box-sizing: border-box; font-family: inherit; background: white; transition: border-color 0.15s, box-shadow 0.15s;" />
                  @if (applyForm.get('dateOfBirth')?.invalid && applyForm.get('dateOfBirth')?.touched) {
                    <p style="font-size: 11px; color: #EF4444; margin: 4px 0 0;">
                      @if (applyForm.get('dateOfBirth')?.hasError('required')) { Date of birth is required. }
                      @if (applyForm.get('dateOfBirth')?.hasError('underage')) { Must be at least 18 years old. }
                    </p>
                  }
                </div>
              </div>

              <div style="margin-bottom: 8px;">
                <label style="display: block; font-size: 12px; font-weight: 600; color: #374151; margin-bottom: 5px;">Phone <span style="font-weight: 400; color: #9CA3AF;">(optional)</span></label>
                <input type="tel" formControlName="phone" placeholder="e.g. +1-555-000-1234" class="apply-input"
                       style="width: 100%; padding: 10px 12px; border-radius: 9px; border: 1.5px solid #D1D5DB; font-size: 14px; color: #111827; outline: none; box-sizing: border-box; font-family: inherit; background: white; transition: border-color 0.15s, box-shadow 0.15s;" />
              </div>

              @if (applyError()) {
                <div style="margin-top: 14px; padding: 10px 14px; border-radius: 10px; background: #FEF2F2; border: 1px solid #FECACA;">
                  <p style="font-size: 12px; color: #DC2626; margin: 0;">{{ applyError() }}</p>
                </div>
              }

            </form>
          </div>

          <!-- Footer -->
          <div style="padding: 14px 20px; display: flex; align-items: center; justify-content: flex-end; gap: 10px; border-top: 1px solid #F3F4F6; background: #FAFAFA;">
            <button type="button" (click)="closeApplyModal()"
                    style="padding: 9px 20px; border-radius: 9px; background: white; border: 1px solid #E5E7EB;
                           font-size: 13px; font-weight: 600; color: #374151; cursor: pointer; font-family: inherit;">
              Cancel
            </button>
            <button type="button" (click)="submitApplication()" [disabled]="applySubmitting()"
                    style="display: flex; align-items: center; gap: 6px; padding: 9px 20px; border-radius: 9px;
                           background-color: #2563EB; color: white; border: none; font-size: 13px; font-weight: 600;
                           cursor: pointer; font-family: inherit; box-shadow: 0 2px 8px rgba(37,99,235,0.3); transition: opacity 0.15s;"
                    [style.opacity]="applySubmitting() ? '0.6' : '1'">
              @if (applySubmitting()) {
                <mat-icon style="font-size: 15px; width: 15px; height: 15px; animation: spin 0.8s linear infinite;">refresh</mat-icon>
                Submitting…
              } @else {
                <mat-icon style="font-size: 15px; width: 15px; height: 15px;">send</mat-icon>
                Submit Application
              }
            </button>
          </div>
        </div>
      </div>
    }

    <style>
      /* ── Search bar ── */
      .search-input:focus { border-color: #2563EB !important; background: white !important; box-shadow: 0 0 0 3px rgba(37,99,235,0.1) !important; }
      .search-input::placeholder { color: #9CA3AF; }

      /* ── Hint chips ── */
      .hint-chip:hover { background: #DBEAFE !important; }

      /* ── Property cards ── */
      .prop-card:hover { box-shadow: 0 8px 24px rgba(0,0,0,0.1) !important; border-color: #CBD5E1 !important; transform: translateY(-2px); }
      .prop-card:hover .card-header { filter: brightness(0.97); }

      /* ── Pagination ── */
      .page-btn:hover:not(:disabled) { background: #F9FAFB !important; }
      .page-btn-disabled { opacity: 0.4; cursor: not-allowed !important; }

      /* ── Modals ── */
      .modal-backdrop { animation: fadeIn 0.18s ease; }
      .modal-panel { animation: slideUp 0.22s ease; }

      /* ── Forms ── */
      .apply-input:focus { border-color: #2563EB !important; box-shadow: 0 0 0 3px rgba(37,99,235,0.12) !important; }
      .apply-input::placeholder { color: #9CA3AF; }

      /* ── Keyframes ── */
      @keyframes fadeIn { from { opacity: 0; } to { opacity: 1; } }
      @keyframes slideUp { from { opacity: 0; transform: translateY(20px); } to { opacity: 1; transform: translateY(0); } }
      @keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }

      /* ── Responsive property grid ── */
      .prop-grid { grid-template-columns: repeat(2, 1fr); }
      @media (min-width: 640px)  { .prop-grid { grid-template-columns: repeat(3, 1fr); } }
      @media (min-width: 1024px) { .prop-grid { grid-template-columns: repeat(4, 1fr); } }
      @media (min-width: 1280px) { .prop-grid { grid-template-columns: repeat(5, 1fr); } }

      /* ── Responsive apply form grid ── */
      .form-grid { grid-template-columns: 1fr; }
      @media (min-width: 480px) { .form-grid { grid-template-columns: 1fr 1fr; } }

      /* ── Modals: rounded on desktop, full-width sheet on mobile ── */
      @media (min-width: 640px) {
        .modal-backdrop { align-items: center !important; padding: 24px !important; }
        .detail-panel { border-radius: 20px !important; }
        .apply-panel  { border-radius: 20px !important; }
      }
      @media (max-width: 639px) {
        .detail-panel { border-radius: 20px 20px 0 0 !important; }
        .apply-panel  { border-radius: 20px 20px 0 0 !important; }
      }

      /* ── Search controls: full-width on very small screens ── */
      @media (max-width: 479px) {
        .search-row { flex-direction: column; }
        .search-controls { width: 100%; justify-content: flex-end; }
      }
    </style>
  `,
})
export class PropertySearchComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly propertyService = inject(PropertyService);
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly router = inject(Router);
  private readonly cdr = inject(ChangeDetectorRef);

  displayed = signal<DisplayProperty[]>([]);
  loading = signal(false);
  isSearchMode = signal(false);
  searchUnavailable = false;
  detailItem = signal<DisplayProperty | null>(null);
  applyPropertyId = signal<string | null>(null);
  applySubmitting = signal(false);
  applyError = signal<string | null>(null);

  applyProperty = computed(() => {
    const id = this.applyPropertyId();
    if (!id) return null;
    return this.displayed().find((d) => d.property.propertyId === id) ?? null;
  });

  applyForm = this.fb.group({
    loanAmount: ['', [Validators.required, Validators.pattern(/^\d+(\.\d{1,2})?$/)]],
    loanPurpose: [''],
    fullName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    ssn: ['', [Validators.required, Validators.pattern(/^\d{3}-\d{2}-\d{4}$/)]],
    dateOfBirth: ['', [Validators.required, ageValidator]],
    phone: [''],
  });

  currentPage = signal(0);
  totalElements = signal(0);
  totalPages = signal(0);
  pageSize = signal(10);

  pageNumbers = computed(() => {
    const total = this.totalPages();
    const current = this.currentPage();
    if (total <= 7) return Array.from({ length: total }, (_, i) => i);
    const pages: number[] = [];
    const addPage = (p: number) => { if (!pages.includes(p)) pages.push(p); };
    addPage(0);
    if (current > 2) pages.push(-1);
    for (let p = Math.max(1, current - 1); p <= Math.min(total - 2, current + 1); p++) addPage(p);
    if (current < total - 3) pages.push(-1);
    addPage(total - 1);
    return pages;
  });

  readonly exampleQueries = [
    'House with more than 2 bedrooms over $500k in Austin',
    'Affordable condo under $600k in Miami',
    'Multi-family investment with rental income',
    'Mountain home near ski resort with fireplace',
    'Urban condo for young professionals in Seattle',
  ];

  searchForm = this.fb.group({ query: [''], size: [10] });

  constructor() {
    this.propertyService.searchUnavailable$
      .pipe(takeUntilDestroyed())
      .subscribe((unavailable) => {
        this.searchUnavailable = unavailable;
        this.cdr.markForCheck();
      });
  }

  ngOnInit(): void {
    this.loadAll(0);
  }

  private loadAll(page: number): void {
    this.loading.set(true);
    const size = this.searchForm.value.size ?? 10;
    this.pageSize.set(size);
    this.propertyService.listAllProperties(page, size).subscribe({
      next: (resp) => {
        this.displayed.set(resp.content.map((p) => ({ property: p })));
        this.currentPage.set(resp.page);
        this.totalElements.set(resp.totalElements);
        this.totalPages.set(resp.totalPages);
        this.loading.set(false);
        this.cdr.detectChanges();
      },
      error: () => { this.loading.set(false); this.cdr.detectChanges(); },
    });
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages() || page === this.currentPage()) return;
    this.loadAll(page);
  }

  applyHint(hint: string): void {
    this.searchForm.patchValue({ query: hint });
    this.search();
  }

  search(): void {
    const query = this.searchForm.value.query?.trim();
    if (!query || this.loading()) return;
    this.loading.set(true);
    this.isSearchMode.set(true);
    const limit = this.searchForm.value.size ?? 10;
    this.propertyService.searchProperties(query, limit).subscribe({
      next: (results: PropertySearchResult[]) => {
        this.displayed.set(results.map((r) => ({ property: r.property, relevanceScore: r.relevanceScore, snippet: r.snippet })));
        this.totalElements.set(results.length);
        this.totalPages.set(1);
        this.currentPage.set(0);
        this.loading.set(false);
        this.cdr.detectChanges();
      },
      error: () => { this.displayed.set([]); this.loading.set(false); this.cdr.detectChanges(); },
    });
  }

  clearSearch(): void {
    this.searchForm.patchValue({ query: '' });
    this.isSearchMode.set(false);
    this.loadAll(0);
  }

  openDetail(item: DisplayProperty): void {
    this.detailItem.set(item);
  }

  closeDetail(): void {
    this.detailItem.set(null);
  }

  applyForLoan(propertyId: string): void {
    this.closeDetail();
    this.applyForm.reset();
    this.applyError.set(null);
    this.applyPropertyId.set(propertyId);
  }

  closeApplyModal(): void {
    this.applyPropertyId.set(null);
    this.applyForm.reset();
    this.applyError.set(null);
  }

  submitApplication(): void {
    if (this.applyForm.invalid) {
      this.applyForm.markAllAsTouched();
      return;
    }
    this.applySubmitting.set(true);
    this.applyError.set(null);
    const v = this.applyForm.value;
    this.loanApplicationService
      .submitLoanApplication({
        fullName: v.fullName!,
        email: v.email!,
        phone: v.phone || undefined,
        dateOfBirth: v.dateOfBirth!,
        ssn: v.ssn!,
        propertyId: this.applyPropertyId()!,
        loanAmount: v.loanAmount!,
        loanPurpose: v.loanPurpose || undefined,
      })
      .subscribe({
        next: (app) => {
          this.applySubmitting.set(false);
          this.closeApplyModal();
          this.snackBar.open('Application submitted successfully!', 'Close', { duration: 3000 });
          this.router.navigate(['/borrower/applications']);
        },
        error: (err) => {
          this.applySubmitting.set(false);
          if (err?.status === 409) {
            this.applyError.set('You already have an active application for this property.');
          } else {
            this.applyError.set('Failed to submit the application. Please check your details and try again.');
          }
        },
      });
  }

  min(a: number, b: number): number { return Math.min(a, b); }

  formatEnum(value: string): string {
    return value.replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  }

  truncate(text: string, max: number): string {
    return text.length > max ? text.slice(0, max).trimEnd() + '…' : text;
  }

  typeColor(type: string): string {
    const map: Record<string, string> = { SINGLE_FAMILY: '#2563EB', CONDO: '#7C3AED', MULTI_FAMILY: '#059669', COMMERCIAL: '#EA580C' };
    return map[type] ?? '#6B7280';
  }

  typeIcon(type: string): string {
    const map: Record<string, string> = { SINGLE_FAMILY: 'home', CONDO: 'apartment', MULTI_FAMILY: 'domain', COMMERCIAL: 'store' };
    return map[type] ?? 'home_work';
  }
}
