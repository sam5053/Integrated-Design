// 本月应还列表只返回还款计划 ID、申请日期和本期剩余应还。
export type RepaymentListStatus =
  | 'SUCCESS'
  | 'ACCOUNT_NOT_FOUND'
  | 'INVALID_INPUT'

export interface CurrentMonthRepaymentItem {
  repaymentId: string
  applicationDate: string
  dueThisMonth: number
}

export interface CurrentMonthRepaymentRequest {
  accountId: string
}

export interface CurrentMonthRepaymentResult {
  status: RepaymentListStatus
  totalDueThisMonth: number
  repayments: CurrentMonthRepaymentItem[]
}

export type RepaymentDetailStatus =
  | 'SUCCESS'
  | 'REPAYMENT_NOT_FOUND'
  | 'REPAYMENT_NOT_OWNED'
  | 'INVALID_INPUT'

export interface RepaymentDetailRequest {
  repaymentId: string
}

export interface RepaymentDetailResult {
  // 明细字段对应当前贷款和银行卡快照，不含完整卡号。
  status: RepaymentDetailStatus
  loanAmount: number | null
  bankName: string | null
  maskedCardNumber: string | null
  applicationDate: string | null
  remainingPeriods: number | null
}
