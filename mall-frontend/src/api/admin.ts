import { http } from './request'

export const adminLogin = (username: string, password: string) =>
  http.post<any>('/admin/user/login', { username, password })
export const adminInfo = () => http.get<any>('/admin/user/info')
export const listAdminUser = () => http.get<any[]>('/admin/user/list')
export const adminListUser = () => http.get<any[]>('/admin/user/list')
export const adminAddUser = (d: any) => http.post<any>('/admin/user/add', d)
export const adminUpdateUser = (d: any) => http.post<any>('/admin/user/update', d)
export const adminDelUser = (id: number) => http.post<any>('/admin/user/delete', null, { params: { id } })
export const adminListRole = () => http.get<any[]>('/admin/role/list')
export const adminListPerm = () => http.get<any[]>('/admin/perm/list')

export const adminListGoods = (params?: any) => http.get<any>('/admin/goods/list', { params })
export const adminAddGoods = (data: any) => http.post<any>('/admin/goods/add', data)
export const adminUpdateGoods = (data: any) => http.post<any>('/admin/goods/update', data)
export const adminDelGoods = (id: number) => http.post<any>('/admin/goods/delete', null, { params: { id } })

export const adminListShop = () => http.get<any[]>('/admin/shop/list')
export const adminAddShop = (d: any) => http.post<any>('/admin/shop/add', d)
export const adminUpdateShop = (d: any) => http.post<any>('/admin/shop/update', d)
export const adminDelShop = (id: number) => http.post<any>('/admin/shop/delete', null, { params: { id } })

export const adminListCategory = () => http.get<any[]>('/admin/goods-category/tree')
export const adminAddCategory = (d: any) => http.post<any>('/admin/goods-category/add', d)
export const adminUpdateCategory = (d: any) => http.post<any>('/admin/goods-category/update', d)
export const adminDelCategory = (id: number) =>
  http.post<any>('/admin/goods-category/delete', null, { params: { id } })

export const adminListSeckill = () => http.get<any[]>('/admin/seckill/list')
export const adminSaveSeckill = (d: any) => http.post<any>('/admin/seckill/save', d)
export const adminToggleSeckill = (id: number, status: number) =>
  http.post<any>('/admin/seckill/updateStatus', null, { params: { id, status } })

export const adminListOrder = (params?: any) => http.get<any>('/admin/order/list', { params })
export const adminShipOrder = (id: number, trackingNo: string) =>
  http.post<any>('/admin/order/ship', null, { params: { id, trackingNo } })

export const adminListRefund = () => http.get<any[]>('/admin/order/refunds')
export const adminAuditRefund = (id: number, pass: boolean, reason?: string) =>
  http.post<any>('/admin/order/refund/audit', { id, pass, reason })
