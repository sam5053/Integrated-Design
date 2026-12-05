// 银行卡绑定的业务状态与接口契约保持一致。
export type BankCardBindingStatus =
  | 'SUCCESS'
  | 'INVALID_INPUT'
  | 'IDENTITY_NOT_VERIFIED'
  | 'CARD_ALREADY_BOUND'

export type BankCardQueryStatus = 'SUCCESS' | 'INVALID_INPUT'

export interface BindBankCardRequest {
  accountId: string
  cardNumber: string
  bankName: string
}

export interface BindBankCardResult {
  status: BankCardBindingStatus
  cardId: string | null
  maskedCardNumber: string | null
}

export interface QueryBankCardsRequest {
  accountId: string
}

export interface BankCardSummary {
  // cardId 用于提交贷款申请；完整卡号不会返回前端。
  cardId: string
  bankName: string
  maskedCardNumber: string
}

export interface QueryBankCardsResult {
  status: BankCardQueryStatus
  bankCards: BankCardSummary[]
}
