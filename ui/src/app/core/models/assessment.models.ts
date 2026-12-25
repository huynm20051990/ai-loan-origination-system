export interface AssessmentResponse {
  id: string;
  loanApplicationId: string;
  status: string;
  ltvRatio?: string;
  debtToIncomeRatio?: string;
  eligibilityScore?: number;
  recommendation?: string;
  notes?: string;
  createdAt: string;
  updatedAt: string;
}
