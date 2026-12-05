import { postJson, USE_MOCK } from '@/services/apiClient'
import type {
  CurrentMonthRepaymentItem,
  CurrentMonthRepaymentRequest,
  CurrentMonthRepaymentResult,
  RepaymentDetailRequest,
  RepaymentDetailResult,
} from '@/types/repayment'

// 演示数据模拟同一个月内两笔未结清还款，总额为 3250.50。
interface MockRepaymentDetail {
  repaymentId: string
  loanAmount: number
  bankName: string
  maskedCardNumber: string
  applicationDate: string
  remainingPeriods: number
}

const mockRepayments: MockRepaymentDetail[] = [
  {
    repaymentId: '5f68b6e8-756b-4f9b-810a-438336da6674',
    loanAmount: 50000,
    bankName: '中国工商银行',
    maskedCardNumber: '**** **** **** 7890',
    applicationDate: '2026-06-15T08:20:00Z',
    remainingPeriods: 8,
  },
  {
    repaymentId: '7eb2f78e-92c2-491a-a99e-3a8a7bc153b3',
    loanAmount: 30000,
    bankName: '中国建设银行',
    maskedCardNumber: '**** **** **** 5678',
    applicationDate: '2026-09-03T03:10:00Z',
    remainingPeriods: 4,
  },
]

const mockDueByRepaymentId: Record<string, number> = {
  '5f68b6e8-756b-4f9b-810a-438336da6674': 1800.25,
  '7eb2f78e-92c2-491a-a99e-3a8a7bc153b3': 1450.25,
}

export async function queryCurrentMonthRepayments(
  request: CurrentMonthRepaymentRequest,
): Promise<CurrentMonthRepaymentResult> {
  let result: CurrentMonthRepaymentResult

  if (USE_MOCK) {
    await wait()
    result = request.accountId.trim()
      ? {
          status: 'SUCCESS',
          totalDueThisMonth: 3250.5,
          repayments: mockRepayments.map(toCurrentMonthItem),
        }
      : {
          status: 'INVALID_INPUT',
          totalDueThisMonth: 0,
          repayments: [],
        }
  } else {
    result = await postJson<CurrentMonthRepaymentResult>(
      '/api/repayments/current-month',
      request,
    )
  }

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
  let result: RepaymentDetailResult

  if (USE_MOCK) {
    await wait()
    const detail = mockRepayments.find(
      (item) => item.repaymentId === request.repaymentId,
    )

    // 明细接口按 repaymentId 定位记录，不额外接收 accountId。
    result = detail
      ? {
          status: 'SUCCESS',
          loanAmount: detail.loanAmount,
          bankName: detail.bankName,
          maskedCardNumber: detail.maskedCardNumber,
          applicationDate: detail.applicationDate,
          remainingPeriods: detail.remainingPeriods,
        }
      : failure('REPAYMENT_NOT_FOUND')
  } else {
    result = await postJson<RepaymentDetailResult>(
      '/api/repayments/detail',
      request,
    )
  }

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

function toCurrentMonthItem(detail: MockRepaymentDetail): CurrentMonthRepaymentItem {
  return {
    repaymentId: detail.repaymentId,
    applicationDate: detail.applicationDate,
    dueThisMonth: mockDueByRepaymentId[detail.repaymentId] ?? 0,
  }
}

function failure(status: RepaymentDetailResult['status']): RepaymentDetailResult {
  return {
    status,
    loanAmount: null,
    bankName: null,
    maskedCardNumber: null,
    applicationDate: null,
    remainingPeriods: null,
  }
}

function wait() {
  return new Promise((resolve) => setTimeout(resolve, 300))
}
