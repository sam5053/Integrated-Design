import type { CurrentUser } from '@/types/auth'

// 当前登录用户只保存在运行内存中，刷新或重启 App 后需要重新登录。
let currentUser: CurrentUser | null = null

export function setCurrentUser(user: CurrentUser): void {
  currentUser = user
}

export function getCurrentUser(): CurrentUser | null {
  return currentUser
}

export function clearCurrentUser(): void {
  currentUser = null
}
