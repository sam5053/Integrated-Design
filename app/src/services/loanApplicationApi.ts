import { postJson, postMultipart } from '@/services/apiClient'
import type {
  CreateLoanApplicationRequest,
  CreateLoanApplicationResult,
  CreateLoanApplicationStatus,
  LoanApplicationSummary,
  QueryLoanApplicationsRequest,
  QueryLoanApplicationsResult,
  SignLoanContractRequest,
  SignLoanContractResult,
  SignLoanContractStatus,
} from '@/types/loanApplication'

export async function queryLoanApplications(
  request: QueryLoanApplicationsRequest,
): Promise<LoanApplicationSummary[]> {
  const result = await postJson<QueryLoanApplicationsResult>(
    '/api/loan-applications/list',
    request,
  )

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
  const result = await postMultipart<CreateLoanApplicationResult>(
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

  if (result.status !== 'SUCCESS') {
    throw new Error(createFailureMessage(result.status))
  }

  return result
}

export async function signLoanContract(
  request: SignLoanContractRequest,
): Promise<SignLoanContractResult> {
  const result = await postJson<SignLoanContractResult>(
    '/api/loan-contracts/sign',
    request,
  )

  if (result.status !== 'SUCCESS') {
    throw new Error(signFailureMessage(result.status))
  }

  return result
}

function createFailureMessage(status: CreateLoanApplicationStatus) {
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
