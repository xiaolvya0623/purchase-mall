import { http } from './request'

export interface UserLoginDTO {
  username: string
  password: string
  phone?: string
  loginType?: string
}

export interface UserRegisterDTO {
  username: string
  password: string
  phone: string
}

export interface UserVO {
  id: number
  username: string
  nickname?: string
  avatar?: string
  phone?: string
  email?: string
  token?: string
}

export const login = (data: UserLoginDTO) => http.post<any>('/api/user/login', data)
export const register = (data: UserRegisterDTO) => http.post<any>('/api/user/register', data)
export const getUserInfo = () => http.get<any>('/api/user/info')