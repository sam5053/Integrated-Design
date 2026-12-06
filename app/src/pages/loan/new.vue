<script setup lang="ts">
// 新增申请页收集金额、已绑定银行卡和申请附件，并以 multipart 提交。
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { createLoanApplication } from '@/services/loanApplicationApi'
import { queryBankCards } from '@/services/bankCardApi'
import { getCurrentUser } from '@/services/currentUser'
import type { BankCardSummary } from '@/types/bankCard'
import type {
  LoanApplicationAttachment,
  LoanTerm,
} from '@/types/loanApplication'

// 表单状态：金额、银行卡列表、选中的卡和附件。
const amount = ref('')
const selectedLoanTerm = ref<LoanTerm>(1)
const cards = ref<BankCardSummary[]>([])
const selectedCardIndex = ref(0)
const attachment = ref<LoanApplicationAttachment | null>(null)
const loading = ref(false)
const cardsLoading = ref(false)
const errorMessage = ref('')

// 契约固定四档期限，页面直接使用 value 提交，label 负责展示。
const loanTerms: Array<{ value: LoanTerm; label: string }> = [
  { value: 0.5, label: '半年' },
  { value: 1, label: '1 年' },
  { value: 2, label: '2 年' },
  { value: 6, label: '6 年' },
]

// 银行卡选择器只需要展示文案，实际提交仍使用 cardId。
const cardLabels = computed(() =>
  cards.value.map((card) => `${card.bankName} ${card.maskedCardNumber}`),
)
const selectedCard = computed(() => cards.value[selectedCardIndex.value] ?? null)
// 三个必填项都存在且没有请求进行中时，提交按钮才启用。
const canSubmit = computed(() => {
  return (
    amount.value.trim().length > 0 &&
    selectedCard.value !== null &&
    attachment.value !== null &&
    !loading.value
  )
})

onShow(async () => {
  // 进入页面先确认实名状态，再加载当前账户可用的银行卡。
  const user = getCurrentUser()

  if (!user) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }

  if (user.realNameStatus !== 'VERIFIED') {
    uni.showToast({ title: '请先完成实名认证', icon: 'none' })
    setTimeout(() => {
      uni.redirectTo({ url: '/pages/real-name/real-name' })
    }, 400)
    return
  }

  cardsLoading.value = true
  try {
    cards.value = await queryBankCards({ accountId: user.accountId })
    selectedCardIndex.value = 0
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '银行卡加载失败'
  } finally {
    cardsLoading.value = false
  }
})

function goBack() {
  uni.navigateBack()
}

function openBankCards() {
  uni.navigateTo({ url: '/pages/bank-card/bank-card' })
}

function handleCardChange(event: { detail: { value: string | number } }) {
  // picker 返回字符串索引，这里统一转换为数组下标。
  selectedCardIndex.value = Number(event.detail.value)
}

function chooseAttachment() {
  errorMessage.value = ''

  // H5 支持 uni.chooseFile；Android App 的 JS 运行时不提供该 API。
  // #ifdef H5
  chooseAttachmentOnH5()
  // #endif

  // #ifdef APP-PLUS
  chooseAttachmentOnApp()
  // #endif
}

function chooseAttachmentOnH5() {
  // 接口只接收一个 applyFile，因此当前页面限制为单文件选择。
  uni.chooseFile({
    count: 1,
    type: 'all',
    extension: ['pdf', 'jpg', 'jpeg', 'png'],
    success(result) {
      const file = Array.isArray(result.tempFiles)
        ? result.tempFiles[0]
        : result.tempFiles
      const path = Array.isArray(result.tempFilePaths)
        ? result.tempFilePaths[0]
        : result.tempFilePaths

      if (!path || !file) {
        errorMessage.value = '未读取到所选文件'
        return
      }

      const nativeFile =
        typeof File !== 'undefined' && file instanceof File ? file : undefined
      const size = 'size' in file ? file.size : 0
      const fileName = nativeFile?.name || path.split('/').pop() || '申请材料'
      setAttachment(path, fileName, size, nativeFile)
    },
    fail(error) {
      if (!String(error?.errMsg).includes('cancel')) {
        errorMessage.value = '选择附件失败'
      }
    },
  })
}

function chooseAttachmentOnApp() {
  // Android 原生文件选择器避免调用 App 端不存在的 uni.chooseFile。
  const android = plus.android as any
  const activity = android.runtimeMainActivity()
  android.importClass(activity)

  const previousOnActivityResult = activity.onActivityResult

  activity.onActivityResult = function (
    requestCode: number,
    resultCode: number,
    data: any,
  ) {
    if (requestCode !== 49321) {
      if (typeof previousOnActivityResult === 'function') {
        previousOnActivityResult.call(
          activity,
          requestCode,
          resultCode,
          data,
        )
      }
      return
    }

    activity.onActivityResult = previousOnActivityResult

    if (resultCode !== activity.RESULT_OK || !data) {
      return
    }

    try {
      copySelectedAndroidFile(activity, data.getData())
    } catch (error) {
      console.error('Android attachment selection failed', error)
      errorMessage.value = '无法读取所选附件'
    }
  }

  const Intent = android.importClass('android.content.Intent')
  const intent = new Intent(Intent.ACTION_GET_CONTENT)
  intent.setType('*/*')
  intent.addCategory(Intent.CATEGORY_OPENABLE)
  intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
  activity.startActivityForResult(intent, 49321)
}

function copySelectedAndroidFile(activity: any, uri: any) {
  const android = plus.android as any
  const resolver = activity.getContentResolver()
  // Native.js 返回的 Java 实例不一定直接暴露方法，统一通过 invoke 调用。
  const invoke = (object: any, method: string, ...args: any[]) =>
    android.invoke(object, method, ...args)
  const mimeType = String(invoke(resolver, 'getType', uri) || '')
  const cursor = invoke(resolver, 'query', uri, null, null, null, null)
  let displayName = ''

  try {
    if (cursor && invoke(cursor, 'moveToFirst')) {
      const nameIndex = Number(invoke(cursor, 'getColumnIndex', '_display_name'))
      if (nameIndex >= 0) {
        displayName = String(invoke(cursor, 'getString', nameIndex) || '')
      }
    }
  } finally {
    if (cursor) {
      invoke(cursor, 'close')
    }
  }

  const mimeExtension =
    mimeType === 'application/pdf'
      ? 'pdf'
      : mimeType === 'image/jpeg'
        ? 'jpg'
        : mimeType === 'image/png'
          ? 'png'
          : ''
  const allowedExtensions = ['pdf', 'jpg', 'jpeg', 'png']
  const originalExtension = displayName.split('.').pop()?.toLowerCase() ?? ''
  const extensionName = allowedExtensions.includes(originalExtension)
    ? originalExtension
    : mimeExtension

  if (!extensionName) {
    errorMessage.value = '仅支持 PDF、JPEG、PNG 格式'
    return
  }

  if (!displayName) {
    displayName = `申请附件-${Date.now()}.${extensionName}`
  } else if (!allowedExtensions.includes(originalExtension)) {
    const baseName = displayName.replace(/\.[^.]+$/, '') || '申请附件'
    displayName = `${baseName}.${extensionName}`
  }

  const safeName = displayName.replace(/[\\/:*?"<>|]/g, '_')
  const File = android.importClass('java.io.File')
  const FileOutputStream = android.importClass('java.io.FileOutputStream')
  const FileUtils = android.importClass('android.os.FileUtils')
  const directory = new File(activity.getCacheDir(), 'loan-attachments')

  if (!directory.exists()) {
    directory.mkdirs()
  }

  const targetFile = new File(directory, `${Date.now()}-${safeName}`)
  const inputStream = invoke(resolver, 'openInputStream', uri)
  const outputStream = new FileOutputStream(targetFile)

  try {
    FileUtils.copy(inputStream, outputStream)
  } finally {
    invoke(inputStream, 'close')
    invoke(outputStream, 'close')
  }

  // App-Plus 的 uploadFile 不会自动识别内部 /data 路径，
  // 必须显式使用 file:// URI，避免被错误拼接到 _www 资源目录。
  const localFilePath = String(targetFile.getAbsolutePath())
  setAttachment(
    `file://${localFilePath}`,
    safeName,
    Number(targetFile.length()),
  )
}

function setAttachment(
  path: string,
  fileName: string,
  size: number,
  file?: File,
) {
  const extensionName = fileName.split('.').pop()?.toLowerCase() ?? ''

  // 10 MB 为当前前端联调上限，真实服务端仍需重复校验。
  if (size > 10 * 1024 * 1024) {
    errorMessage.value = '附件不能超过 10 MB'
    return
  }

  if (!['pdf', 'jpg', 'jpeg', 'png'].includes(extensionName)) {
    errorMessage.value = '仅支持 PDF、JPEG、PNG 格式'
    return
  }

  attachment.value = {
    path,
    name: fileName,
    size,
    file,
  }
}

function removeAttachment() {
  attachment.value = null
}

async function submit() {
  // 金额必须是正数且最多两位小数，避免格式错误数据进入请求。
  errorMessage.value = ''

  if (!/^(?:0|[1-9]\d*)(?:\.\d{1,2})?$/.test(amount.value.trim())) {
    errorMessage.value = '申请金额必须大于 0，且最多两位小数'
    return
  }

  const loanAmount = Number(amount.value)
  if (!Number.isFinite(loanAmount) || loanAmount <= 0) {
    errorMessage.value = '申请金额必须大于 0'
    return
  }

  if (!selectedCard.value) {
    errorMessage.value = '请选择已绑定的银行卡'
    return
  }

  if (!attachment.value) {
    errorMessage.value = '请上传申请材料'
    return
  }

  const user = getCurrentUser()
  if (!user) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }

  loading.value = true
  try {
    // 页面只传 cardId，不传完整卡号或脱敏卡号。
    await createLoanApplication({
      accountId: user.accountId,
      loanAmount,
      loanTerm: selectedLoanTerm.value,
      cardId: selectedCard.value.cardId,
      attachment: attachment.value,
    })

    uni.showToast({
      title: '申请提交成功',
      icon: 'success',
    })

    setTimeout(() => {
      uni.navigateBack()
    }, 500)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '申请提交失败'
  } finally {
    loading.value = false
  }
}

function formatFileSize(size: number) {
  // 根据文件大小选择合适的展示单位。
  if (!size) return ''
  if (size < 1024 * 1024) return `${Math.ceil(size / 1024)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}
</script>

<template>
  <view class="page">
    <view class="header">
      <text class="back" @tap="goBack">返回</text>
      <text class="title">新增申请</text>
      <view class="header-space"></view>
    </view>

    <view class="form">
      <text class="form-title">填写申请信息</text>

      <text class="label">申请金额</text>
      <view class="amount-input">
        <text class="currency">¥</text>
        <input
          v-model="amount"
          class="input amount-field"
          type="digit"
          aria-label="申请金额"
          :maxlength="16"
          placeholder="请输入申请金额"
        />
      </view>

      <text class="label">贷款期限</text>
      <view class="term-options">
        <view
          v-for="term in loanTerms"
          :key="term.value"
          class="term-option"
          :class="{ selected: selectedLoanTerm === term.value }"
          :aria-label="term.label"
          @tap="selectedLoanTerm = term.value"
        >
          {{ term.label }}
        </view>
      </view>

      <text class="label">收款银行卡</text>
      <view v-if="cardsLoading" class="select-placeholder">正在加载银行卡</view>
      <picker
        v-else-if="cards.length > 0"
        mode="selector"
        :value="selectedCardIndex"
        :range="cardLabels"
        @change="handleCardChange"
      >
        <view class="select-control" aria-label="选择银行卡">
          <view class="select-copy">
            <text class="select-title">{{ selectedCard?.bankName }}</text>
            <text class="select-card">{{ selectedCard?.maskedCardNumber }}</text>
          </view>
          <text class="select-arrow">›</text>
        </view>
      </picker>
      <view v-else class="no-card">
        <view>
          <text class="no-card-title">暂无已绑定银行卡</text>
          <text class="no-card-desc">请先绑定一张本人银行卡</text>
        </view>
        <text class="bind-link" @tap="openBankCards">去绑定</text>
      </view>

      <text class="label">申请附件</text>
      <view v-if="attachment" class="attachment-card">
        <view class="file-mark">文</view>
        <view class="file-copy">
          <text class="file-name">{{ attachment.name }}</text>
          <text class="file-size">{{ formatFileSize(attachment.size) }}</text>
        </view>
        <text class="remove-file" @tap="removeAttachment">删除</text>
      </view>
      <view v-else class="upload-box" @tap="chooseAttachment">
        <text class="upload-plus">+</text>
        <text class="upload-title">添加附件</text>
        <text class="upload-hint">支持 PDF、JPEG、PNG，最大 10 MB</text>
      </view>

      <text v-if="errorMessage" class="error">{{ errorMessage }}</text>

      <button class="button" :disabled="!canSubmit" @tap="submit">
        {{ loading ? '提交中' : '提交申请' }}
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

.form {
  margin: -54rpx 32rpx 40rpx;
  padding: 40rpx 34rpx;
  border-radius: 16rpx;
  background: #ffffff;
}

.form-title {
  display: block;
  margin-bottom: 34rpx;
  font-size: 34rpx;
  font-weight: 700;
  color: #172421;
}

.label {
  display: block;
  margin-bottom: 12rpx;
  font-size: 24rpx;
  color: #45534f;
}

.amount-input {
  height: 96rpx;
  display: flex;
  align-items: center;
  margin-bottom: 28rpx;
  padding: 0 22rpx;
  border: 1rpx solid #dbe4de;
  border-radius: 10rpx;
  background: #f9fbfa;
}

.currency {
  margin-right: 10rpx;
  font-size: 30rpx;
  font-weight: 600;
  color: #176b59;
}

.input {
  font-size: 27rpx;
}

.amount-field {
  height: 92rpx;
  flex: 1;
}

.term-options {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10rpx;
  margin-bottom: 28rpx;
}

.term-option {
  height: 72rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 21rpx;
  color: #45534f;
  border: 1rpx solid #dbe4de;
  border-radius: 8rpx;
  background: #f9fbfa;
}

.term-option.selected {
  color: #ffffff;
  border-color: #176b59;
  background: #176b59;
}

.select-control,
.no-card,
.attachment-card {
  min-height: 96rpx;
  display: flex;
  align-items: center;
  margin-bottom: 28rpx;
  padding: 18rpx 22rpx;
  border: 1rpx solid #dbe4de;
  border-radius: 10rpx;
  background: #f9fbfa;
}

.select-placeholder {
  margin-bottom: 28rpx;
  padding: 30rpx 22rpx;
  font-size: 22rpx;
  color: #83908b;
  border: 1rpx solid #dbe4de;
  border-radius: 10rpx;
}

.select-copy {
  min-width: 0;
  flex: 1;
}

.select-title {
  display: block;
  font-size: 25rpx;
  font-weight: 600;
  color: #172421;
}

.select-card {
  display: block;
  margin-top: 6rpx;
  font-size: 20rpx;
  color: #83908b;
}

.select-arrow {
  margin-left: 16rpx;
  font-size: 34rpx;
  color: #9aa6a2;
}

.no-card {
  justify-content: space-between;
}

.no-card-title {
  display: block;
  font-size: 24rpx;
  font-weight: 600;
  color: #45534f;
}

.no-card-desc {
  display: block;
  margin-top: 5rpx;
  font-size: 20rpx;
  color: #83908b;
}

.bind-link {
  padding-left: 16rpx;
  font-size: 22rpx;
  color: #176b59;
}

.upload-box {
  display: flex;
  align-items: center;
  flex-direction: column;
  margin-bottom: 28rpx;
  padding: 34rpx 24rpx;
  border: 1rpx dashed #bfd1c8;
  border-radius: 12rpx;
  background: #f7faf8;
}

.upload-plus {
  font-size: 42rpx;
  line-height: 1;
  color: #176b59;
}

.upload-title {
  margin-top: 12rpx;
  font-size: 24rpx;
  font-weight: 600;
  color: #31534a;
}

.upload-hint {
  margin-top: 8rpx;
  text-align: center;
  font-size: 19rpx;
  line-height: 1.5;
  color: #83908b;
}

.file-mark {
  width: 58rpx;
  height: 58rpx;
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  font-size: 22rpx;
  font-weight: 700;
  color: #176b59;
  border-radius: 10rpx;
  background: #e9f4ef;
}

.file-copy {
  min-width: 0;
  flex: 1;
  margin-left: 16rpx;
}

.file-name {
  display: block;
  font-size: 22rpx;
  color: #24332f;
  word-break: break-all;
}

.file-size {
  display: block;
  margin-top: 5rpx;
  font-size: 19rpx;
  color: #83908b;
}

.remove-file {
  flex: 0 0 auto;
  margin-left: 16rpx;
  font-size: 21rpx;
  color: #b84238;
}

.error {
  display: block;
  margin-bottom: 18rpx;
  font-size: 22rpx;
  color: #bd3d32;
}

.button {
  width: 100%;
  height: 94rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: 10rpx;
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
</style>
