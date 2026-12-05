<script setup lang="ts">
// 注册页收集用户名、手机号和密码，提交成功后回到登录页。
import { computed, ref } from 'vue'
import { registerAccount } from '@/services/authApi'

// 表单字段与确认密码分开保存，便于在提交前做一致性校验。
const username = ref('')
const phone = ref('')
const password = ref('')
const confirmPassword = ref('')
// 交互状态用于控制密码显示、提交中状态和错误文案。
const showPassword = ref(false)
const loading = ref(false)
const errorMessage = ref('')

// 只有字段完整、两次密码一致且没有请求进行中时才允许提交。
const canSubmit = computed(() => {
  return (
    username.value.trim().length > 0 &&
    phone.value.length > 0 &&
    phone.value.length <= 11 &&
    password.value.length >= 6 &&
    confirmPassword.value === password.value &&
    !loading.value
  )
})

async function handleRegister() {
  // 先做前端校验，服务端仍会再次校验唯一性和字段合法性。
  errorMessage.value = ''

  if (!username.value.trim()) {
    errorMessage.value = '请输入用户名'
    return
  }

  if (phone.value.length === 0) {
    errorMessage.value = '请输入手机号'
    return
  }

  if (phone.value.length > 11) {
    errorMessage.value = '手机号不能超过 11 位'
    return
  }

  if (password.value.length < 6) {
    errorMessage.value = '密码不能少于 6 位'
    return
  }

  if (confirmPassword.value !== password.value) {
    errorMessage.value = '两次输入的密码不一致'
    return
  }

  loading.value = true

  try {
    await registerAccount({
      username: username.value.trim(),
      password: password.value,
      phone: phone.value,
    })

    uni.showToast({
      title: '注册成功',
      icon: 'success',
    })

    setTimeout(() => {
      uni.reLaunch({ url: '/pages/login/login' })
    }, 500)
  } catch (error) {
    // authApi 会把用户名/手机号重复等业务状态转换成可展示的错误。
    errorMessage.value = error instanceof Error ? error.message : '注册失败'
  } finally {
    loading.value = false
  }
}

function goLogin() {
  // 使用 reLaunch 清空注册页导航栈，回到登录入口。
  uni.reLaunch({ url: '/pages/login/login' })
}
</script>

<template>
  <view class="page">
    <view class="header">
      <image class="logo" src="/static/brand-icon.png" mode="aspectFill" />
      <text class="brand">融信贷</text>
    </view>

    <view class="form">
      <text class="title">注册账户</text>
      <text class="hint">请填写用户名、手机号和密码</text>

      <text class="label">用户名</text>
      <input
        v-model="username"
        class="input"
        type="text"
        aria-label="用户名"
        :maxlength="64"
        placeholder="请输入用户名"
      />

      <text class="label">手机号</text>
      <input
        v-model="phone"
        class="input"
        type="number"
        aria-label="手机号"
        :maxlength="11"
        placeholder="请输入手机号"
      />

      <text class="label">密码</text>
      <view class="password-box">
        <!-- #ifdef H5 -->
        <input
          v-model="password"
          class="password-input"
          :class="{ masked: !showPassword }"
          type="text"
          aria-label="密码"
          :maxlength="32"
          placeholder="请输入密码"
        />
        <!-- #endif -->
        <!-- #ifndef H5 -->
        <input
          v-model="password"
          class="password-input"
          type="text"
          aria-label="密码"
          :password="!showPassword"
          :maxlength="32"
          placeholder="请输入密码"
        />
        <!-- #endif -->
        <text class="toggle" @tap="showPassword = !showPassword">
          {{ showPassword ? '隐藏' : '显示' }}
        </text>
      </view>

      <text class="label">确认密码</text>
      <view class="password-box">
        <!-- #ifdef H5 -->
        <input
          v-model="confirmPassword"
          class="password-input"
          :class="{ masked: !showPassword }"
          type="text"
          aria-label="确认密码"
          :maxlength="32"
          placeholder="请再次输入密码"
        />
        <!-- #endif -->
        <!-- #ifndef H5 -->
        <input
          v-model="confirmPassword"
          class="password-input"
          type="text"
          aria-label="确认密码"
          :password="!showPassword"
          :maxlength="32"
          placeholder="请再次输入密码"
        />
        <!-- #endif -->
        <text class="toggle" @tap="showPassword = !showPassword">
          {{ showPassword ? '隐藏' : '显示' }}
        </text>
      </view>

      <text v-if="errorMessage" class="error">{{ errorMessage }}</text>

      <button class="button" :disabled="!canSubmit" @tap="handleRegister">
        {{ loading ? '注册中' : '注册' }}
      </button>

      <text class="back" @tap="goLogin">返回登录</text>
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
    calc(var(--status-bar-height) + 44rpx)
    48rpx
    100rpx;
  background: #123f36;
}

.logo {
  width: 76rpx;
  height: 76rpx;
  margin-right: 20rpx;
  border-radius: 14rpx;
}

.brand {
  font-size: 36rpx;
  font-weight: 700;
  color: #ffffff;
}

.form {
  margin: -50rpx 32rpx 0;
  padding: 40rpx 34rpx;
  border-radius: 18rpx;
  background: #ffffff;
}

.title {
  display: block;
  font-size: 42rpx;
  font-weight: 700;
  color: #172421;
}

.hint {
  display: block;
  margin: 12rpx 0 36rpx;
  font-size: 22rpx;
  color: #83908b;
}

.label {
  display: block;
  margin-bottom: 12rpx;
  font-size: 24rpx;
  color: #45534f;
}

.input {
  height: 92rpx;
  margin-bottom: 26rpx;
  padding: 0 22rpx;
  font-size: 27rpx;
  border: 1rpx solid #dbe4de;
  border-radius: 10rpx;
  background: #f9fbfa;
}

.password-box {
  height: 92rpx;
  display: flex;
  align-items: center;
  margin-bottom: 26rpx;
  padding: 0 22rpx;
  border: 1rpx solid #dbe4de;
  border-radius: 10rpx;
  background: #f9fbfa;
}

.password-input {
  height: 88rpx;
  flex: 1;
  font-size: 27rpx;
}

.masked {
  -webkit-text-security: disc;
}

.toggle {
  padding-left: 16rpx;
  font-size: 22rpx;
  color: #176b59;
}

.error {
  display: block;
  margin-bottom: 20rpx;
  font-size: 22rpx;
  color: #bd3d32;
}

.button {
  width: 100%;
  height: 94rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 27rpx;
  font-weight: 600;
  color: #ffffff;
  border-radius: 10rpx;
  background: #123f36;
}

.button[disabled] {
  color: #9aa6a2;
  background: #e8eeeb;
}

.back {
  display: block;
  margin-top: 28rpx;
  text-align: center;
  font-size: 22rpx;
  color: #176b59;
}
</style>
