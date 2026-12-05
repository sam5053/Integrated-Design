<script setup lang="ts">
// 还款操作当前为空页面，只保留登录守卫和返回导航。
import { onShow } from '@dcloudio/uni-app'
import { getCurrentUser } from '@/services/currentUser'

onShow(() => {
  // 刷新或直接进入时，未登录用户必须回到登录页。
  if (!getCurrentUser()) {
    uni.reLaunch({ url: '/pages/login/login' })
  }
})

function goBack() {
  uni.navigateBack()
}
</script>

<template>
  <view class="page">
    <view class="header">
      <text class="back" @tap="goBack">返回</text>
      <text class="title">还款</text>
      <view class="header-space"></view>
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
</style>
