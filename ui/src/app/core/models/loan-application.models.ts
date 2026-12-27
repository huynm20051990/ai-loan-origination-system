export interface ApplicationStatus {
  value: string;
  displayName: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface SubmitLoanApplicationRequest {
  fullName: string;
  email: string;
  phone?: string;
  dateOfBirth: string;
  ssn: string;
  propertyId: string;
  loanAmount: string;
  loanPurpose?: string;
}

export interface UpdateLoanApplicationStatusRequest {
  status: string;
  reason?: string;
}

export interface LoanApplicationResponse {
  id: string;
  applicationNumber: string;
  borrowerId: string;
  fullName: string;
  email: string;
  phone?: string;
  dateOfBirth: string;
  ssn: string;
  propertyId: string;
  loanAmount: string;
  loanPurpose?: string;
  status: ApplicationStatus;
  reason?: string;
  createdAt: string;
}
