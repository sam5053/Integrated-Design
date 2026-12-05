// 所有 HTTP 请求的统一入口，避免各业务页面重复处理地址和错误。
const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '')

// Mock 只影响接口服务层，页面无需关心当前使用模拟数据还是真实后端。
export const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'

// 发送 JSON 请求，并把 HTTP 非 2xx 响应转换为可展示的异常。
export function postJson<T>(
  path: string,
  data: UniApp.RequestOptions['data'],
): Promise<T> {
  if (!API_BASE_URL) {
    return Promise.reject(new Error('请先在 .env.local 中配置后端地址'))
  }

  return new Promise((resolve, reject) => {
    uni.request({
      url: `${API_BASE_URL}${path}`,
      method: 'POST',
      data,
      header: {
        'Content-Type': 'application/json; charset=UTF-8',
      },
      success(response) {
        if (response.statusCode >= 200 && response.statusCode < 300) {
          resolve(response.data as T)
          return
        }

        reject(new Error(`请求失败：${response.statusCode}`))
      },
      fail() {
        reject(new Error('网络请求失败，请检查后端地址和网络'))
      },
    })
  })
}

export interface UploadAttachment {
  filePath: string
  name: string
  file?: File
}

// multipart 请求用于同时提交普通字段和申请附件。
export function postMultipart<T>(
  path: string,
  attachment: UploadAttachment,
  formData: Record<string, string>,
): Promise<T> {
  if (!API_BASE_URL) {
    return Promise.reject(new Error('请先在 .env.local 中配置后端地址'))
  }

  return new Promise((resolve, reject) => {
    const options: UniApp.UploadFileOption = {
      url: `${API_BASE_URL}${path}`,
      filePath: attachment.filePath,
      name: 'applyFile',
      formData,
      header: {
        Accept: 'application/json',
      },
      success(response) {
        let data: T

        try {
          data = (
            typeof response.data === 'string'
              ? JSON.parse(response.data)
              : response.data
          ) as T
        } catch {
          reject(new Error('服务端返回了无法解析的数据'))
          return
        }

        if (response.statusCode >= 200 && response.statusCode < 300) {
          resolve(data)
          return
        }

        reject(new Error(`请求失败：${response.statusCode}`))
      },
      fail() {
        reject(new Error('附件上传失败，请检查网络和文件'))
      },
    }

    if (attachment.file) {
      options.file = attachment.file
    }

    uni.uploadFile(options)
  })
}
