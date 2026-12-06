import { postJson } from '@/services/apiClient'
import type {
  CurrentMonthRepaymentRequest,
  CurrentMonthRepaymentResult,
  RepaymentDetailRequest,
  RepaymentDetailResult,
} from '@/types/repayment'

export async function queryCurrentMonthRepayments(
  request: CurrentMonthRepaymentRequest,
): Promise<CurrentMonthRepaymentResult> {
  const result = await postJson<CurrentMonthRepaymentResult>(
    '/api/repayments/current-month',
    request,
  )

  if (result.status === 'ACCOUNT_NOT_FOUND') {
    throw new Error('账户不存在，请重新登录')
  }

  if (result.status !== 'SUCCESS') {
    throw new Error('本月应还信息加载失败')
  }

  return result
}

export async function queryRepaymentDetail(
  request: RepaymentDetailRequest,
): Promise<RepaymentDetailResult> {
  const result = await postJson<RepaymentDetailResult>(
    '/api/repayments/detail',
    request,
  )

  if (result.status === 'REPAYMENT_NOT_FOUND') {
    throw new Error('还款记录不存在')
  }

  if (result.status === 'REPAYMENT_NOT_OWNED') {
    throw new Error('无权查看该还款记录')
  }

  if (result.status !== 'SUCCESS') {
    throw new Error('还款详情加载失败')
  }

  return result
}
