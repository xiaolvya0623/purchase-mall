import { http } from './request'

export interface SeckillVO {
  id: number
  name: string
  startTime: string
  endTime: string
  status: number
  goods?: any[]
}

export const listSeckill = () => http.get<SeckillVO[]>('/api/seckill/list')
export const getSeckill = (id: number) => http.get<SeckillVO>(`/api/seckill/${id}`)
export const seckillBuy = (goodsId: number, userId: number) =>
  http.post<any>('/api/seckill/buy', null, { params: { goodsId, userId } })
