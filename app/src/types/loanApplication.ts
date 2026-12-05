// 贷款申请状态决定页面展示的进度文案和可用操作。
export type LoanApplicationStatus =
  | 'SUBMITTED'
  | 'UNDER_REVIEW'
  | 'APPROVED'
  | 'REJECTED'
  | 'CONTRACT_SIGNED'
  | 'DISBURSED'
  | 'REPAYING'
  | 'COMPLETED'

// 契约只允许半年、一年、两年和六年四档期限，单位统一为年。
export type LoanTerm = 0.5 | 1 | 2 | 6

export interface LoanApplicationSummary {
  // 列表契约以业务字段为主；applicationId 用于后续合同入口。
  applicationId?: string | null
  loanAmount: number
  loanTerm: LoanTerm
  applicationDate: string
  bankName: string
  maskedCardNumber: string
  applicationStatus: LoanApplicationStatus
}

export type LoanApplicationListStatus =
  | 'SUCCESS'
  | 'ACCOUNT_NOT_FOUND'
  | 'INVALID_INPUT'

export interface QueryLoanApplicationsRequest {
  accountId: string
}

export interface QueryLoanApplicationsResult {
  status: LoanApplicationListStatus
  applications: LoanApplicationSummary[]
}

export type CreateLoanApplicationStatus =
  | 'SUCCESS'
  | 'ACCOUNT_NOT_FOUND'
  | 'IDENTITY_NOT_VERIFIED'
  | 'CARD_NOT_FOUND'
  | 'INVALID_LOAN_AMOUNT'
  | 'INVALID_LOAN_TERM'
  | 'APPLY_FILE_REQUIRED'
  | 'APPLY_FILE_INVALID'
  | 'UPLOAD_FAILED'

export interface CreateLoanApplicationResult {
  status: CreateLoanApplicationStatus
  applicationId: string | null
  applicationDate: string | null
  applicationStatus: LoanApplicationStatus | null
}

export interface LoanApplicationAttachment {
  path: string
  name: string
  size: number
  file?: File
}

export interface CreateLoanApplicationRequest {
  // 提交申请时必须使用银行卡稳定 ID，而不是脱敏卡号。
  accountId: string
  loanAmount: number
  loanTerm: LoanTerm
  cardId: string
  attachment: LoanApplicationAttachment
}

export interface SignLoanContractRequest {
  applicationId: string
}

export type SignLoanContractStatus =
  | 'SUCCESS'
  | 'APPLICATION_NOT_FOUND'
  | 'APPLICATION_NOT_APPROVED'
  | 'CONTRACT_ALREADY_SIGNED'
  | 'CONTRACT_SIGN_FAILED'

export interface SignLoanContractResult {
  status: SignLoanContractStatus
  contractId: string | null
}
