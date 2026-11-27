import axios, { type AxiosInstance, type InternalAxiosRequestConfig, type AxiosResponse } from 'axios'
import { showToast } from 'vant'

/** 后端统一响应结构：Result<T> */
export interface ApiResult<T = unknown> {
  code: number
  msg: string
  data: T
}

const service: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 15000
})

// 请求拦截器：自动携带 access token
service.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = localStorage.getItem('fc_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器：剥离 Result 外壳，code 非 200 视为业务错误
service.interceptors.response.use(
  (response: AxiosResponse<ApiResult>) => {
    const res = response.data
    if (res.code !== 200) {
      showToast(res.msg || '请求失败')
      return Promise.reject(new Error(res.msg || 'Error'))
    }
    return res.data as never
  },
  (error) => {
    const msg = error?.response?.data?.msg || error.message || '网络异常，请稍后重试'
    showToast(msg)
    return Promise.reject(error)
  }
)

export default service
