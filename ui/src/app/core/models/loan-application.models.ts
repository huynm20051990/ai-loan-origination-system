export interface ApplicationStatus {
  value: string;
  displayName: string;
}

export interface SubmitLoanApplicationRequest {
  borrowerId: string;
  propertyId: string;
  loanAmount: string;
  ssn: string;
  dateOfBirth: string;
  annualIncome: string;
  employmentStatus: string;
  creditScore?: number;
}

export interface UpdateLoanApplicationStatusRequest {
  status: string;
  reason?: string;
}

export interface LoanApplicationResponse {
  id: string;
  applicationNumber: string;
  borrowerId: string;
  propertyId: string;
  loanAmount: string;
  status: ApplicationStatus;
  ssn?: string;
  dateOfBirth: string;
  annualIncome: string;
  employmentStatus: string;
  creditScore?: number;
  reason?: string;
  submittedAt: string;
  updatedAt: string;
}
