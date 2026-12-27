import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AssessmentResponse } from '../models/assessment.models';

@Injectable({ providedIn: 'root' })
export class AssessmentService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiGatewayUrl}/api/v1/assessments`;

  startAssessment(loanApplicationId: string): Observable<AssessmentResponse> {
    return this.http.post<AssessmentResponse>(this.baseUrl, { loanApplicationId });
  }

  getAssessment(id: string): Observable<AssessmentResponse> {
    return this.http.get<AssessmentResponse>(`${this.baseUrl}/${id}`);
  }

  getAssessmentByApplicationId(loanApplicationId: string): Observable<AssessmentResponse> {
    return this.http.get<AssessmentResponse>(
      `${this.baseUrl}/by-application/${loanApplicationId}`
    );
  }
}
