import { postJson } from '@/services/apiClient'
import type {
  BankCardSummary,
  BindBankCardRequest,
  BindBankCardResult,
  QueryBankCardsRequest,
  QueryBankCardsResult,
} from '@/types/bankCard'

export async function queryBankCards(
  request: QueryBankCardsRequest,
): Promise<BankCardSummary[]> {
  const result = await postJson<QueryBankCardsResult>(
    '/api/bank-cards/query',
    request,
  )

  if (result.status !== 'SUCCESS') {
    throw new Error('登录状态异常，请重新登录')
  }

  return result.bankCards
}

export async function bindBankCard(
  request: BindBankCardRequest,
): Promise<BindBankCardResult> {
  const result = await postJson<BindBankCardResult>(
    '/api/bank-cards/bind',
    request,
  )

  if (result.status !== 'SUCCESS') {
    throw new Error(bindingMessage(result.status))
  }

  return result
}

function bindingMessage(status: BindBankCardResult['status']) {
  const messages: Record<BindBankCardResult['status'], string> = {
    SUCCESS: '银行卡绑定成功',
    INVALID_INPUT: '请补齐银行名称和银行卡号',
    IDENTITY_NOT_VERIFIED: '请先完成实名认证',
    CARD_ALREADY_BOUND: '该银行卡已绑定',
  }

  return messages[status]
}
