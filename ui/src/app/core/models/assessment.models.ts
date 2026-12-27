export interface CreditReportData {
  creditScore: number;
  totalDebt: string;
  openAccounts: number;
}

export interface EmploymentHistoryData {
  currentEmployer: string;
  yearsEmployed: number;
  annualSalary: string;
}

export interface FinancialData {
  monthlyIncome: string;
  monthlyExpenses: string;
  assets: string;
}

export interface LlmDecisionData {
  eligible: boolean;
  reason: string;
}

export interface AssessmentResponse {
  id: string;
  loanApplicationId: string;
  status: string;
  eligibilityReason?: string;
  createdAt: string;
  completedAt?: string;
  creditReport?: CreditReportData;
  employmentHistory?: EmploymentHistoryData;
  financialData?: FinancialData;
  llmDecision?: LlmDecisionData;
}
