import { http } from './request'

export interface GoodsVO {
  id: number
  name: string
  price: number
  originPrice?: number
  cover?: string
  images?: string
  stock: number
  sales: number
  categoryId?: number
  categoryName?: string
  shopId?: number
  shopName?: string
  status?: number
  description?: string
}

export interface CategoryVO {
  id: number
  name: string
  children?: CategoryVO[]
}

export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
}

export const listGoods = (params: {
  keyword?: string
  categoryId?: number
  page?: number
  size?: number
}) => http.get<PageResult<GoodsVO>>('/api/goods/list', { params })

export const getGoods = (id: number) => http.get<GoodsVO>(`/api/goods/${id}`)
export const listCategories = () => http.get<CategoryVO[]>('/api/goods-category/tree')
export const listShops = () => http.get<any[]>('/api/shop/list')
export const getShop = (id: number) => http.get<any>(`/api/shop/${id}`)
