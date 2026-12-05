<script setup lang="ts">
// 本月应还页加载还款汇总，并允许进入单笔详情或还款操作占位页。
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { queryCurrentMonthRepayments } from '@/services/repaymentApi'
import { getCurrentUser } from '@/services/currentUser'
import type { CurrentUser } from '@/types/auth'
import type { CurrentMonthRepaymentItem } from '@/types/repayment'

// 页面状态：当前用户、本月总额、明细和请求状态。
const user = ref<CurrentUser | null>(null)
const totalDueThisMonth = ref(0)
const repayments = ref<CurrentMonthRepaymentItem[]>([])
const loading = ref(false)
const errorMessage = ref('')

const verified = computed(() => user.value?.realNameStatus === 'VERIFIED')

onShow(async () => {
  // 每次显示都重新查询，避免还款后仍显示旧的应还总额。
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
    const result = await queryCurrentMonthRepayments({
      accountId: currentUser.accountId,
    })
    totalDueThisMonth.value = result.totalDueThisMonth
    repayments.value = result.repayments
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '本月应还加载失败'
  } finally {
    loading.value = false
  }
})

function goBack() {
  uni.navigateBack()
}

function openPay() {
  uni.navigateTo({ url: '/pages/repayment/pay' })
}

function openDetail(item: CurrentMonthRepaymentItem) {
  // repaymentId 是明细接口唯一需要的查询参数。
  uni.navigateTo({
    url: `/pages/repayment/detail?repaymentId=${encodeURIComponent(item.repaymentId)}`,
  })
}

function formatAmount(amount: number) {
  // 本月金额统一保留两位小数。
  return amount.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })
}

function formatDate(value: string) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value

  const pad = (number: number) => String(number).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function shortRepaymentId(repaymentId: string) {
  // 列表空间有限，只展示 UUID 前八位；详情页展示完整 ID。
  return `#${repaymentId.slice(0, 8).toUpperCase()}`
}
</script>

<template>
  <view class="page">
    <view class="header">
      <text class="back" @tap="goBack">返回</text>
      <text class="title">还款</text>
      <text class="pay-entry" @tap="openPay">还款</text>
    </view>

    <view class="content">
      <view class="summary-panel">
        <view v-if="loading" class="summary-loading">正在加载本月应还</view>
        <view v-else-if="!verified" class="summary-loading">请先完成实名认证</view>
        <view v-else-if="errorMessage" class="summary-loading">{{ errorMessage }}</view>
        <template v-else>
          <text class="total">
            <text class="currency">¥</text>
            {{ formatAmount(totalDueThisMonth) }}
          </text>
          <text class="summary-label">本月应还</text>
        </template>
      </view>

      <view class="section-heading">
        <text class="section-title">还款明细</text>
        <text class="section-count">{{ repayments.length }} 笔</text>
      </view>

      <view v-if="!loading && verified && !errorMessage" class="repayment-table">
        <view class="table-head">
          <text class="col-id">ID</text>
          <text class="col-date">申请日期</text>
          <text class="col-amount">本月应还</text>
        </view>

        <view v-if="repayments.length === 0" class="empty-state">
          <text class="empty-title">本月没有应还款项</text>
          <text class="empty-desc">已还清或暂无还款计划</text>
        </view>

        <view
          v-for="item in repayments"
          v-else
          :key="item.repaymentId"
          class="table-row"
          @tap="openDetail(item)"
        >
          <text class="col-id row-id">{{ shortRepaymentId(item.repaymentId) }}</text>
          <text class="col-date">{{ formatDate(item.applicationDate) }}</text>
          <text class="col-amount row-amount">¥{{ formatAmount(item.dueThisMonth) }}</text>
        </view>
      </view>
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

.pay-entry {
  width: 100rpx;
  padding: 10rpx 12rpx;
  text-align: center;
  font-size: 21rpx;
  color: #ffffff;
  border: 1rpx solid rgba(255, 255, 255, 0.42);
  border-radius: 8rpx;
}

.content {
  margin-top: 28rpx;
  padding: 0 32rpx 48rpx;
}

.summary-panel {
  display: flex;
  align-items: center;
  flex-direction: column;
  padding: 50rpx 30rpx 44rpx;
  border: 1rpx solid #e3eae6;
  border-radius: 16rpx;
  background: #ffffff;
}

.total {
  font-size: 54rpx;
  font-weight: 700;
  line-height: 1.2;
  color: #172421;
}

.currency {
  margin-right: 5rpx;
  font-size: 32rpx;
}

.summary-label {
  margin-top: 14rpx;
  font-size: 24rpx;
  color: #71807a;
}

.summary-loading {
  padding: 24rpx 0;
  font-size: 22rpx;
  color: #83908b;
}

.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 34rpx 6rpx 16rpx;
}

.section-title {
  font-size: 27rpx;
  font-weight: 700;
  color: #172421;
}

.section-count {
  font-size: 21rpx;
  color: #71807a;
}

.repayment-table {
  overflow: hidden;
  border: 1rpx solid #e3eae6;
  border-radius: 14rpx;
  background: #ffffff;
}

.table-head,
.table-row {
  display: flex;
  align-items: center;
}

.table-head {
  min-height: 70rpx;
  padding: 0 20rpx;
  font-size: 19rpx;
  color: #83908b;
  background: #f7faf8;
}

.table-row {
  min-height: 92rpx;
  padding: 14rpx 20rpx;
  border-top: 1rpx solid #edf1ee;
}

.col-id {
  width: 178rpx;
  flex: 0 0 auto;
}

.col-date {
  min-width: 0;
  flex: 1;
  text-align: center;
}

.col-amount {
  width: 168rpx;
  flex: 0 0 auto;
  text-align: right;
}

.row-id {
  font-size: 21rpx;
  font-weight: 600;
  color: #176b59;
}

.row-amount {
  font-size: 22rpx;
  font-weight: 600;
  color: #172421;
}

.empty-state {
  display: flex;
  align-items: center;
  flex-direction: column;
  padding: 46rpx 24rpx;
  border-top: 1rpx solid #edf1ee;
}

.empty-title {
  font-size: 25rpx;
  font-weight: 600;
  color: #45534f;
}

.empty-desc {
  margin-top: 8rpx;
  font-size: 20rpx;
  color: #83908b;
}
</style>
