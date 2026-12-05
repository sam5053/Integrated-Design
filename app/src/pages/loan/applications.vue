<script setup lang="ts">
// 申请列表展示当前用户的全部贷款申请，并根据状态控制合同入口。
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import {
  queryLoanApplications,
  signLoanContract,
} from '@/services/loanApplicationApi'
import { getCurrentUser } from '@/services/currentUser'
import type { CurrentUser } from '@/types/auth'
import type {
  LoanApplicationStatus,
  LoanApplicationSummary,
} from '@/types/loanApplication'

// 页面状态：用户、申请列表和请求过程数据。
const user = ref<CurrentUser | null>(null)
const applications = ref<LoanApplicationSummary[]>([])
const loading = ref(false)
const errorMessage = ref('')
const signingApplicationId = ref('')

// 未实名账户只能查看提示，不能新增贷款申请。
const verified = computed(() => user.value?.realNameStatus === 'VERIFIED')

onShow(async () => {
  // 每次回到列表都重新拉取，确保新增申请和审核状态及时刷新。
  const currentUser = getCurrentUser()

  if (!currentUser) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }

  user.value = currentUser
  if (currentUser.realNameStatus !== 'VERIFIED') {
    return
  }

  loading.value = true
  errorMessage.value = ''

  try {
    applications.value = await queryLoanApplications({
      accountId: currentUser.accountId,
    })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '申请加载失败'
  } finally {
    loading.value = false
  }
})

function goBack() {
  uni.navigateBack()
}

function openNewApplication() {
  if (!verified.value) {
    uni.showToast({ title: '请先完成实名认证', icon: 'none' })
    return
  }

  uni.navigateTo({ url: '/pages/loan/new' })
}

async function signContract(application: LoanApplicationSummary) {
  // 仅审核通过的申请允许签署合同，服务端仍会再次校验状态和归属。
  if (application.applicationStatus !== 'APPROVED') {
    return
  }

  if (!application.applicationId) {
    uni.showToast({ title: '申请编号缺失', icon: 'none' })
    return
  }

  if (signingApplicationId.value) {
    return
  }

  signingApplicationId.value = application.applicationId

  try {
    await signLoanContract({
      applicationId: application.applicationId,
    })

    const index = applications.value.findIndex(
      (item) => item.applicationId === application.applicationId,
    )
    if (index >= 0) {
      applications.value[index] = {
        ...applications.value[index],
        applicationStatus: 'CONTRACT_SIGNED',
      }
    }

    uni.showToast({
      title: '签署成功',
      icon: 'success',
    })
  } catch (error) {
    uni.showToast({
      title: error instanceof Error ? error.message : '合同签署失败',
      icon: 'none',
    })
  } finally {
    signingApplicationId.value = ''
  }
}

function statusInfo(status: LoanApplicationStatus) {
  // 业务状态集中映射为页面文案和样式色调。
  const statuses: Record<
    LoanApplicationStatus,
    { label: string; tone: string }
  > = {
    SUBMITTED: { label: '审核中', tone: 'pending' },
    UNDER_REVIEW: { label: '审核处理中', tone: 'pending' },
    APPROVED: { label: '审核通过', tone: 'approved' },
    REJECTED: { label: '审核拒绝', tone: 'rejected' },
    CONTRACT_SIGNED: { label: '合同已签署', tone: 'approved' },
    DISBURSED: { label: '已放款', tone: 'approved' },
    REPAYING: { label: '还款中', tone: 'active' },
    COMPLETED: { label: '已结清', tone: 'complete' },
  }

  return statuses[status]
}

function formatAmount(amount: number) {
  // 金额统一展示两位小数和千分位。
  return amount.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })
}

function formatLoanTerm(loanTerm: number) {
  return loanTerm === 0.5 ? '半年' : `${loanTerm} 年`
}

function formatDate(value: string) {
  // 接口返回 UTC 时间，页面按本地年月日展示。
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value

  const pad = (number: number) => String(number).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}
</script>

<template>
  <view class="page">
    <view class="header">
      <text class="back" @tap="goBack">返回</text>
      <text class="title">贷款申请</text>
      <view class="header-space"></view>
    </view>

    <view class="content">
      <view class="section-heading">
        <view>
          <text class="eyebrow">贷款进度</text>
          <text class="section-title">我的申请</text>
        </view>
        <text class="application-count">{{ applications.length }} 笔</text>
      </view>

      <view v-if="!verified" class="state-card">
        <text class="state-title">尚未完成实名认证</text>
        <text class="state-desc">完成实名认证后才能提交贷款申请</text>
      </view>

      <view v-else-if="loading" class="state-card">
        <text class="state-title">正在加载申请</text>
        <text class="state-desc">请稍候</text>
      </view>

      <view v-else-if="errorMessage" class="state-card">
        <text class="state-title">加载失败</text>
        <text class="state-desc">{{ errorMessage }}</text>
      </view>

      <view v-else-if="applications.length === 0" class="state-card">
        <view class="empty-mark">申</view>
        <text class="state-title">还没有贷款申请</text>
        <text class="state-desc">提交申请后可以在这里查看审核进度</text>
      </view>

      <view v-else class="application-list">
        <view
          v-for="application in applications"
          :key="application.applicationId || `${application.applicationDate}-${application.loanAmount}`"
          class="application-card"
        >
          <view class="card-head">
            <view class="amount-box">
              <text class="amount-label">申请金额</text>
              <text class="amount">
                <text class="currency">¥</text>
                {{ formatAmount(application.loanAmount) }}
              </text>
            </view>
            <text
              class="status"
              :class="statusInfo(application.applicationStatus).tone"
            >
              {{ statusInfo(application.applicationStatus).label }}
            </text>
          </view>

          <view class="meta-row">
            <text class="meta-label">申请日期</text>
            <text class="meta-value">{{ formatDate(application.applicationDate) }}</text>
          </view>
          <view class="meta-row">
            <text class="meta-label">贷款期限</text>
            <text class="meta-value">{{ formatLoanTerm(application.loanTerm) }}</text>
          </view>
          <view class="meta-row">
            <text class="meta-label">收款银行卡</text>
            <text class="meta-value bank-value">
              {{ application.bankName }} {{ application.maskedCardNumber }}
            </text>
          </view>

          <view
            v-if="application.applicationStatus === 'APPROVED'"
            class="contract-entry"
            @tap="signContract(application)"
          >
            <text class="contract-hint">审核已通过，可以继续签署合同</text>
            <text class="contract-action">
              {{
                signingApplicationId === application.applicationId
                  ? '签署中'
                  : '签署合同 ›'
              }}
            </text>
          </view>
        </view>
      </view>

      <button class="new-application" @tap="openNewApplication">
        <text class="plus">+</text>
        <text>新增申请</text>
      </button>
    </view>
  </view>
</template>

<style scoped>
.page {
  min-height: 100vh;
  background: #f4f7f5;
}

.header {
  display: flex;
  align-items: center;
  padding:
    calc(var(--status-bar-height) + 30rpx)
    40rpx
    100rpx;
  background: #123f36;
}

.back {
  width: 100rpx;
  font-size: 22rpx;
  color: #ffffff;
}

.title {
  flex: 1;
  text-align: center;
  font-size: 34rpx;
  font-weight: 700;
  color: #ffffff;
}

.header-space {
  width: 100rpx;
}

.content {
  margin-top: 28rpx;
  padding: 0 32rpx 48rpx;
}

.section-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding: 0 6rpx;
}

.eyebrow {
  display: block;
  margin-bottom: 6rpx;
  font-size: 19rpx;
  color: #83908b;
}

.section-title {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  color: #172421;
}

.application-count {
  font-size: 21rpx;
  color: #71807a;
}

.application-list {
  margin-top: 20rpx;
}

.application-card,
.state-card {
  border: 1rpx solid #e3eae6;
  border-radius: 14rpx;
  background: #ffffff;
}

.application-card {
  margin-bottom: 18rpx;
  padding: 28rpx;
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.amount-box {
  min-width: 0;
  flex: 1;
}

.amount-label,
.meta-label {
  font-size: 20rpx;
  color: #83908b;
}

.amount {
  display: block;
  margin-top: 8rpx;
  font-size: 38rpx;
  font-weight: 700;
  color: #172421;
}

.currency {
  margin-right: 4rpx;
  font-size: 25rpx;
}

.status {
  flex: 0 0 auto;
  margin-left: 16rpx;
  padding: 6rpx 14rpx;
  font-size: 19rpx;
  border-radius: 6rpx;
}

.status.pending {
  color: #9b642f;
  background: #fff1e3;
}

.status.approved,
.status.complete {
  color: #176b59;
  background: #e9f4ef;
}

.status.rejected {
  color: #b84238;
  background: #fcebea;
}

.status.active {
  color: #315b85;
  background: #eaf2f9;
}

.meta-row {
  display: flex;
  align-items: flex-start;
  margin-top: 15rpx;
}

.meta-label {
  width: 132rpx;
  flex: 0 0 auto;
}

.meta-value {
  min-width: 0;
  flex: 1;
  text-align: right;
  font-size: 21rpx;
  color: #45534f;
  word-break: break-all;
}

.bank-value {
  line-height: 1.5;
}

.contract-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 22rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid #edf1ee;
}

.contract-hint {
  padding-right: 18rpx;
  font-size: 19rpx;
  line-height: 1.5;
  color: #71807a;
}

.contract-action {
  flex: 0 0 auto;
  font-size: 22rpx;
  font-weight: 600;
  color: #176b59;
}

.state-card {
  display: flex;
  align-items: center;
  flex-direction: column;
  margin-top: 20rpx;
  padding: 52rpx 34rpx;
}

.empty-mark {
  width: 70rpx;
  height: 70rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 27rpx;
  font-weight: 700;
  color: #176b59;
  border-radius: 12rpx;
  background: #e9f4ef;
}

.state-title {
  margin-top: 22rpx;
  font-size: 27rpx;
  font-weight: 600;
  color: #172421;
}

.state-desc {
  margin-top: 10rpx;
  text-align: center;
  font-size: 21rpx;
  line-height: 1.6;
  color: #83908b;
}

.new-application {
  width: 100%;
  height: 94rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: 30rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: #ffffff;
  border-radius: 10rpx;
  background: #123f36;
}

.plus {
  margin-right: 10rpx;
  font-size: 34rpx;
  font-weight: 400;
}
</style>
