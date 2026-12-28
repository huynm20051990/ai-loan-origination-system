import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, BehaviorSubject } from 'rxjs';
import { tap } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import {
  LoanApplicationResponse,
  PagedResponse,
  SubmitLoanApplicationRequest,
  UpdateLoanApplicationStatusRequest,
} from '../models/loan-application.models';

@Injectable({ providedIn: 'root' })
export class LoanApplicationService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiGatewayUrl}/api/v1/loan-applications`;

  readonly applications$ = new BehaviorSubject<LoanApplicationResponse[]>([]);

  submitLoanApplication(req: SubmitLoanApplicationRequest): Observable<LoanApplicationResponse> {
    return this.http.post<LoanApplicationResponse>(this.baseUrl, req).pipe(
      tap((app) => this.addApplication(app))
    );
  }

  getLoanApplication(id: string): Observable<LoanApplicationResponse> {
    return this.http.get<LoanApplicationResponse>(`${this.baseUrl}/${id}`);
  }

  updateStatus(
    id: string,
    req: UpdateLoanApplicationStatusRequest
  ): Observable<LoanApplicationResponse> {
    return this.http.patch<LoanApplicationResponse>(`${this.baseUrl}/${id}/status`, req);
  }

  getLoanApplicationsForBanker(
    status: string | null,
    page: number = 0,
    size: number = 20
  ): Observable<PagedResponse<LoanApplicationResponse>> {
    const params: Record<string, string> = {
      page: page.toString(),
      size: size.toString(),
    };
    if (status) {
      params['status'] = status;
    }
    return this.http.get<PagedResponse<LoanApplicationResponse>>(`${this.baseUrl}/banker`, {
      params,
    });
  }

  getLoanApplicationForBanker(id: string): Observable<LoanApplicationResponse> {
    return this.http.get<LoanApplicationResponse>(`${this.baseUrl}/banker/${id}`);
  }

  loadApplications(): Observable<LoanApplicationResponse[]> {
    return this.http.get<LoanApplicationResponse[]>(this.baseUrl).pipe(
      tap((apps) => this.applications$.next(apps))
    );
  }

  addApplication(app: LoanApplicationResponse): void {
    const current = this.applications$.getValue();
    this.applications$.next([...current, app]);
  }

  updateApplication(app: LoanApplicationResponse): void {
    const current = this.applications$.getValue();
    this.applications$.next(current.map((a) => (a.id === app.id ? app : a)));
  }

  removeApplication(id: string): void {
    const current = this.applications$.getValue();
    this.applications$.next(current.filter((a) => a.id !== id));
  }
}
