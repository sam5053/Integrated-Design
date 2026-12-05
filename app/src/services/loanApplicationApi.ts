import { postJson, postMultipart, USE_MOCK } from '@/services/apiClient'
import { queryBankCards } from '@/services/bankCardApi'
import type {
  CreateLoanApplicationRequest,
  CreateLoanApplicationResult,
  CreateLoanApplicationStatus,
  LoanTerm,
  LoanApplicationSummary,
  QueryLoanApplicationsRequest,
  QueryLoanApplicationsResult,
  SignLoanContractRequest,
  SignLoanContractResult,
  SignLoanContractStatus,
} from '@/types/loanApplication'

// Mock 申请额外保存账户 ID 和附件名，用于按用户隔离和演示列表。
interface MockLoanApplication extends LoanApplicationSummary {
  accountId: string
  attachmentName?: string
}

const runtime = globalThis as typeof globalThis & {
  __mockLoanApplications?: MockLoanApplication[]
  __mockVerifiedAccountIds?: Set<string>
}

const mockApplications = runtime.__mockLoanApplications ?? []
runtime.__mockLoanApplications = mockApplications

export async function queryLoanApplications(
  request: QueryLoanApplicationsRequest,
): Promise<LoanApplicationSummary[]> {
  let result: QueryLoanApplicationsResult

  if (USE_MOCK) {
    await wait()
    ensureMockApplications(request.accountId)

    result = request.accountId.trim()
      ? {
          status: 'SUCCESS',
          applications: mockApplications
            .filter((application) => application.accountId === request.accountId)
            .sort(
              (left, right) =>
                Date.parse(right.applicationDate) - Date.parse(left.applicationDate),
            )
            .map(toSummary),
        }
      : { status: 'INVALID_INPUT', applications: [] }
  } else {
    result = await postJson<QueryLoanApplicationsResult>(
      '/api/loan-applications/list',
      request,
    )
  }

  if (result.status === 'ACCOUNT_NOT_FOUND') {
    throw new Error('账户不存在，请重新登录')
  }

  if (result.status !== 'SUCCESS') {
    throw new Error('申请信息加载失败')
  }

  return result.applications
}

export async function createLoanApplication(
  request: CreateLoanApplicationRequest,
): Promise<CreateLoanApplicationResult> {
  let result: CreateLoanApplicationResult

  if (USE_MOCK) {
    await wait(600)
    result = await createMockApplication(request)
  } else {
    // 真实接口要求 multipart/form-data，附件字段固定为 applyFile。
    result = await postMultipart<CreateLoanApplicationResult>(
      '/api/loan-applications',
      {
        filePath: request.attachment.path,
        name: request.attachment.name,
        file: request.attachment.file,
      },
      {
        accountId: request.accountId,
        loanAmount: request.loanAmount.toFixed(2),
        loanTerm: String(request.loanTerm),
        cardId: request.cardId,
      },
    )
  }

  if (result.status !== 'SUCCESS') {
    throw new Error(createFailureMessage(result.status))
  }

  return result
}

// 只有审核通过的申请才能签署合同，成功后申请状态会变为 CONTRACT_SIGNED。
export async function signLoanContract(
  request: SignLoanContractRequest,
): Promise<SignLoanContractResult> {
  let result: SignLoanContractResult

  if (USE_MOCK) {
    await wait(500)
    const application = mockApplications.find(
      (item) => item.applicationId === request.applicationId,
    )

    if (!application) {
      result = signFailure('APPLICATION_NOT_FOUND')
    } else if (application.applicationStatus === 'CONTRACT_SIGNED') {
      result = signFailure('CONTRACT_ALREADY_SIGNED')
    } else if (application.applicationStatus !== 'APPROVED') {
      result = signFailure('APPLICATION_NOT_APPROVED')
    } else {
      application.applicationStatus = 'CONTRACT_SIGNED'
      result = {
        status: 'SUCCESS',
        contractId: `mock-contract-${request.applicationId}`,
      }
    }
  } else {
    result = await postJson<SignLoanContractResult>(
      '/api/loan-contracts/sign',
      request,
    )
  }

  if (result.status !== 'SUCCESS') {
    throw new Error(signFailureMessage(result.status))
  }

  return result
}

async function createMockApplication(
  request: CreateLoanApplicationRequest,
): Promise<CreateLoanApplicationResult> {
  // Mock 按真实业务顺序校验账户、实名、金额、附件和银行卡归属。
  if (!request.accountId.trim()) {
    return createFailure('ACCOUNT_NOT_FOUND')
  }

  if (!runtime.__mockVerifiedAccountIds?.has(request.accountId)) {
    return createFailure('IDENTITY_NOT_VERIFIED')
  }

  if (!Number.isFinite(request.loanAmount) || request.loanAmount <= 0) {
    return createFailure('INVALID_LOAN_AMOUNT')
  }

  if (!isValidLoanTerm(request.loanTerm)) {
    return createFailure('INVALID_LOAN_TERM')
  }

  if (!request.attachment.path) {
    return createFailure('APPLY_FILE_REQUIRED')
  }

  const cards = await queryBankCards({ accountId: request.accountId })
  const selectedCard = cards.find((card) => card.cardId === request.cardId)

  if (!selectedCard) {
    return createFailure('CARD_NOT_FOUND')
  }

  const applicationId = `mock-application-${Date.now()}`
  const applicationDate = new Date().toISOString()

  mockApplications.unshift({
    accountId: request.accountId,
    applicationId,
    loanAmount: request.loanAmount,
    loanTerm: request.loanTerm,
    applicationDate,
    bankName: selectedCard.bankName,
    maskedCardNumber: selectedCard.maskedCardNumber,
    applicationStatus: 'SUBMITTED',
    attachmentName: request.attachment.name,
  })

  return {
    status: 'SUCCESS',
    applicationId,
    applicationDate,
    applicationStatus: 'SUBMITTED',
  }
}

function ensureMockApplications(accountId: string) {
  // 首次进入时注入一笔已通过和一笔审核中的演示申请。
  if (
    !accountId ||
    mockApplications.some((application) => application.accountId === accountId)
  ) {
    return
  }

  mockApplications.push(
    {
      accountId,
      applicationId: `mock-approved-${accountId}`,
      loanAmount: 50000,
      loanTerm: 1,
      applicationDate: '2026-11-28T02:15:30Z',
      bankName: '中国工商银行',
      maskedCardNumber: '**** **** **** 7890',
      applicationStatus: 'APPROVED',
    },
    {
      accountId,
      applicationId: `mock-review-${accountId}`,
      loanAmount: 20000,
      loanTerm: 0.5,
      applicationDate: '2026-11-20T08:30:00Z',
      bankName: '中国建设银行',
      maskedCardNumber: '**** **** **** 5678',
      applicationStatus: 'UNDER_REVIEW',
    },
  )
}

function toSummary(application: MockLoanApplication): LoanApplicationSummary {
  return {
    applicationId: application.applicationId,
    loanAmount: application.loanAmount,
    loanTerm: application.loanTerm,
    applicationDate: application.applicationDate,
    bankName: application.bankName,
    maskedCardNumber: application.maskedCardNumber,
    applicationStatus: application.applicationStatus,
  }
}

function createFailure(
  status: CreateLoanApplicationStatus,
): CreateLoanApplicationResult {
  return {
    status,
    applicationId: null,
    applicationDate: null,
    applicationStatus: null,
  }
}

function createFailureMessage(status: CreateLoanApplicationStatus) {
  // 状态到提示文案的映射集中维护，页面只负责展示异常信息。
  const messages: Record<CreateLoanApplicationStatus, string> = {
    SUCCESS: '申请提交成功',
    ACCOUNT_NOT_FOUND: '账户不存在，请重新登录',
    IDENTITY_NOT_VERIFIED: '请先完成实名认证',
    CARD_NOT_FOUND: '银行卡不存在，请刷新后重新选择',
    INVALID_LOAN_AMOUNT: '申请金额必须大于 0，且最多两位小数',
    INVALID_LOAN_TERM: '贷款期限无效，请重新选择',
    APPLY_FILE_REQUIRED: '请上传申请材料',
    APPLY_FILE_INVALID: '附件格式不正确',
    UPLOAD_FAILED: '附件上传失败，请稍后重试',
  }

  return messages[status]
}

function isValidLoanTerm(loanTerm: number): loanTerm is LoanTerm {
  return [0.5, 1, 2, 6].includes(loanTerm)
}

function signFailure(status: SignLoanContractStatus): SignLoanContractResult {
  return {
    status,
    contractId: null,
  }
}

function signFailureMessage(status: SignLoanContractStatus) {
  const messages: Record<SignLoanContractStatus, string> = {
    SUCCESS: '合同签署成功',
    APPLICATION_NOT_FOUND: '贷款申请不存在',
    APPLICATION_NOT_APPROVED: '申请尚未审核通过',
    CONTRACT_ALREADY_SIGNED: '合同已经签署',
    CONTRACT_SIGN_FAILED: '合同签署失败，请稍后重试',
  }

  return messages[status]
}

function wait(milliseconds = 300) {
  return new Promise((resolve) => setTimeout(resolve, milliseconds))
}
