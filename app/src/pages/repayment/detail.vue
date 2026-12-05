<script setup lang="ts">
// 还款详情页根据 repaymentId 查询对应贷款和银行卡快照。
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { queryRepaymentDetail } from '@/services/repaymentApi'
import { getCurrentUser } from '@/services/currentUser'
import type { RepaymentDetailResult } from '@/types/repayment'

const repaymentId = ref('')
const detail = ref<RepaymentDetailResult | null>(null)
const loading = ref(false)
const errorMessage = ref('')

onLoad(async (options) => {
  // 页面参数只保存 repaymentId，accountId 由后端登录会话确定。
  repaymentId.value = String(options?.repaymentId ?? '')

  if (!getCurrentUser()) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }

  if (!repaymentId.value) {
    errorMessage.value = '还款记录 ID 缺失'
    return
  }

  loading.value = true
  try {
    detail.value = await queryRepaymentDetail({
      repaymentId: repaymentId.value,
    })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '还款详情加载失败'
  } finally {
    loading.value = false
  }
})

function goBack() {
  uni.navigateBack()
}

function formatAmount(amount: number | null) {
  // 接口失败时金额为 null，页面显示占位符而不是 0。
  if (amount === null) return '-'
  return amount.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })
}

function formatDate(value: string | null) {
  // 日期为空或格式异常时保留可读的占位结果。
  if (!value) return '-'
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
      <text class="title">还款详情</text>
      <view class="header-space"></view>
    </view>

    <view class="content">
      <view v-if="loading" class="state-card">正在加载还款详情</view>
      <view v-else-if="errorMessage" class="state-card">{{ errorMessage }}</view>
      <view v-else-if="detail" class="detail-card">
        <view class="id-block">
          <text class="id-label">还款记录 ID</text>
          <text class="repayment-id">{{ repaymentId }}</text>
        </view>

        <view class="detail-row">
          <text class="detail-label">贷款金额</text>
          <text class="detail-value amount">
            ¥{{ formatAmount(detail.loanAmount) }}
          </text>
        </view>
        <view class="detail-row">
          <text class="detail-label">收款银行卡</text>
          <view class="detail-value bank-block">
            <text>{{ detail.bankName || '-' }}</text>
            <text class="masked-card">{{ detail.maskedCardNumber || '-' }}</text>
          </view>
        </view>
        <view class="detail-row">
          <text class="detail-label">申请日期</text>
          <text class="detail-value">{{ formatDate(detail.applicationDate) }}</text>
        </view>
        <view class="detail-row">
          <text class="detail-label">剩余期数</text>
          <text class="detail-value">
            {{ detail.remainingPeriods ?? '-' }} 期
          </text>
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

.header-space {
  width: 100rpx;
}

.content {
  margin-top: 28rpx;
  padding: 0 32rpx 48rpx;
}

.state-card,
.detail-card {
  border: 1rpx solid #e3eae6;
  border-radius: 14rpx;
  background: #ffffff;
}

.state-card {
  padding: 54rpx 30rpx;
  text-align: center;
  font-size: 22rpx;
  color: #83908b;
}

.detail-card {
  padding: 30rpx;
}

.id-block {
  padding-bottom: 24rpx;
  border-bottom: 1rpx solid #edf1ee;
}

.id-label {
  display: block;
  font-size: 20rpx;
  color: #83908b;
}

.repayment-id {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  line-height: 1.5;
  color: #176b59;
  word-break: break-all;
}

.detail-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 24rpx 0;
  border-bottom: 1rpx solid #edf1ee;
}

.detail-row:last-child {
  padding-bottom: 0;
  border-bottom: 0;
}

.detail-label {
  width: 170rpx;
  flex: 0 0 auto;
  font-size: 22rpx;
  color: #83908b;
}

.detail-value {
  min-width: 0;
  flex: 1;
  text-align: right;
  font-size: 23rpx;
  color: #24332f;
  word-break: break-all;
}

.amount {
  font-size: 27rpx;
  font-weight: 700;
  color: #172421;
}

.bank-block {
  display: flex;
  flex-direction: column;
}

.masked-card {
  margin-top: 6rpx;
  font-size: 20rpx;
  color: #71807a;
}
</style>
