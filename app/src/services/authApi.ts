import { postJson } from '@/services/apiClient'
import type {
  LoginCommand,
  LoginResult,
  RegisterAccountCommand,
  RegisterAccountResult,
  VerifyIdentityRequest,
  VerifyIdentityResult,
} from '@/types/auth'

export async function loginByRole(command: LoginCommand): Promise<LoginResult> {
  const result = await postJson<LoginResult>('/api/auth/login', command)

  // HTTP 200 仍可能包含业务失败，必须继续检查登录状态。
  if (result.loginStatus !== 'SUCCESS') {
    throw new Error(loginMessage(result.loginStatus))
  }

  return result
}

export async function registerAccount(
  command: RegisterAccountCommand,
): Promise<RegisterAccountResult> {
  const result = await postJson<RegisterAccountResult>(
    '/api/accounts/register',
    command,
  )

  if (result.registrationStatus !== 'SUCCESS') {
    throw new Error(registerMessage(result.registrationStatus))
  }

  return result
}

export async function verifyIdentity(
  request: VerifyIdentityRequest,
): Promise<VerifyIdentityResult> {
  const result = await postJson<VerifyIdentityResult>(
    '/api/identity/verify',
    request,
  )

  if (result.status !== 'SUCCESS') {
    throw new Error(identityMessage(result.status))
  }

  return result
}

function loginMessage(status: LoginResult['loginStatus']) {
  const messages: Record<LoginResult['loginStatus'], string> = {
    SUCCESS: '登录成功',
    INVALID_INPUT: '请填写账号、密码和登录角色',
    ACCOUNT_NOT_FOUND: '账号不存在',
    PASSWORD_INCORRECT: '密码错误',
    ROLE_MISMATCH: '登录角色不匹配',
  }

  return messages[status]
}

function registerMessage(status: RegisterAccountResult['registrationStatus']) {
  const messages: Record<RegisterAccountResult['registrationStatus'], string> = {
    SUCCESS: '注册成功',
    USERNAME_ALREADY_EXISTS: '用户名已存在',
    PHONE_ALREADY_EXISTS: '手机号已注册',
    INVALID_INPUT: '注册信息不完整',
  }

  return messages[status]
}

function identityMessage(status: VerifyIdentityResult['status']) {
  const messages: Record<VerifyIdentityResult['status'], string> = {
    SUCCESS: '实名认证成功',
    INVALID_INPUT: '姓名或身份证号不正确',
    IDENTITY_ALREADY_BOUND: '该身份证号已绑定其他账户',
    EXTERNAL_REJECTED: '实名认证未通过',
    PENDING_CONFIRMATION: '实名认证待确认，请稍后重试',
  }

  return messages[status]
}
