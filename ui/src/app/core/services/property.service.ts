import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, BehaviorSubject, catchError, of } from 'rxjs';
import { map, tap } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import {
  AddPropertyRequest,
  UpdatePropertyRequest,
  PropertyResponse,
  PropertySearchResult,
  SemanticSearchResultResponse,
  PagedResponse,
} from '../models/property.models';

@Injectable({ providedIn: 'root' })
export class PropertyService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiGatewayUrl}/api/v1/properties`;

  readonly searchUnavailable$ = new BehaviorSubject<boolean>(false);

  addProperty(req: AddPropertyRequest): Observable<PropertyResponse> {
    return this.http.post<PropertyResponse>(this.baseUrl, req);
  }

  updateProperty(
    id: string,
    sellerId: string,
    req: UpdatePropertyRequest
  ): Observable<PropertyResponse> {
    const headers = new HttpHeaders({ 'X-Seller-Id': sellerId });
    return this.http.put<PropertyResponse>(`${this.baseUrl}/${id}`, req, { headers });
  }

  getProperty(id: string): Observable<PropertyResponse> {
    return this.http.get<PropertyResponse>(`${this.baseUrl}/${id}`);
  }

  listSellerProperties(sellerId: string): Observable<PropertyResponse[]> {
    return this.http.get<PropertyResponse[]>(
      `${environment.apiGatewayUrl}/api/v1/sellers/${sellerId}/properties`
    );
  }

  deleteProperty(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  listAllProperties(page: number, size: number): Observable<PagedResponse<PropertyResponse>> {
    return this.http.get<PagedResponse<PropertyResponse>>(
      `${this.baseUrl}?page=${page}&size=${size}`
    );
  }

  searchProperties(query: string, limit: number): Observable<PropertySearchResult[]> {
    return this.http
      .post<SemanticSearchResultResponse[]>(`${this.baseUrl}/search`, { query, limit })
      .pipe(
        map((results) =>
          results.map((r) => ({
            property: {
              propertyId: r.propertyId,
              sellerId: r.sellerId,
              address: r.address,
              propertyType: r.propertyType,
              usage: r.usage,
              ownershipStatus: r.ownershipStatus,
              yearBuilt: r.yearBuilt,
              askingPrice: r.askingPrice,
              bedrooms: r.bedrooms,
              bathrooms: r.bathrooms,
              squareFootage: r.squareFootage,
              description: r.description,
              createdAt: r.createdAt,
            } as PropertyResponse,
            relevanceScore: r.relevanceScore,
          }))
        ),
        tap(() => this.searchUnavailable$.next(false)),
        catchError((error) => {
          if (error.status === 404 || error.status === 501) {
            this.searchUnavailable$.next(true);
          }
          return of([]);
        })
      );
  }
}
