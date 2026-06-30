import axios, { type AxiosInstance, type AxiosRequestConfig, type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'

const instance: AxiosInstance = axios.create({
  baseURL: '',
  timeout: 15000,
})

instance.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const tok = localStorage.getItem('mall_token')
  if (tok) (config.headers as any)['gateway-token'] = tok
  return config
})

instance.interceptors.response.use(
  (res) => {
    const data = res.data as any
    if (data && typeof data === 'object' && 'success' in data) {
      if (data.success === false) {
        ElMessage.error(data.errorMsg || data.msg || data.message || '请求失败')
        return Promise.reject(data)
      }
    }
    return data
  },
  (err) => {
    const msg = err?.response?.data?.errorMsg || err?.response?.data?.msg || err?.response?.data?.message || err.message || '网络错误'
    ElMessage.error(msg)
    if (err?.response?.status === 401) {
      localStorage.removeItem('mall_token')
      location.hash = '#/login'
    }
    return Promise.reject(err)
  },
)

export const http = {
  get<T = any>(url: string, config?: AxiosRequestConfig): Promise<T> {
    return instance.get(url, config) as unknown as Promise<T>
  },
  post<T = any>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
    return instance.post(url, data, config) as unknown as Promise<T>
  },
  put<T = any>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
    return instance.put(url, data, config) as unknown as Promise<T>
  },
  delete<T = any>(url: string, config?: AxiosRequestConfig): Promise<T> {
    return instance.delete(url, config) as unknown as Promise<T>
  },
}