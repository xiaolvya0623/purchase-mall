import { http } from './request'

export interface CartItem {
  goodsId: number
  quantity: number
  checked: boolean
}

export const listCart = () => http.get<any[]>('/api/cart/list')
export const addCart = (data: CartItem) => http.post<any>('/api/cart/add', data)
export const updateCart = (data: CartItem) => http.post<any>('/api/cart/update', data)
export const deleteCart = (goodsId: number) => http.post<any>('/api/cart/delete', null, { params: { goodsId } })

export const createOrder = (data: {
  address?: string
  receiver?: string
  phone?: string
  itemIds?: number[]
}) => http.post<any>('/api/order/create', data)
export const listMyOrder = (params?: { status?: number }) =>
  http.get<any[]>('/api/order/my', { params })
export const getOrder = (id: number) => http.get<any>(`/api/order/${id}`)
export const refundOrder = (orderId: number, reason: string) =>
  http.post<any>('/api/order/refund', { orderId, reason })
