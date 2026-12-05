<script setup lang="ts">
// 合同页当前为占位实现，后续接入合同内容和签署接口。
function goBack() {
  uni.navigateBack()
}
</script>

<template>
  <view class="page">
    <view class="header">
      <text class="back" @tap="goBack">返回</text>
      <text class="title">合同</text>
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
