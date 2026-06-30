import { defineStore } from 'pinia'
import { login, register, getUserInfo, type UserLoginDTO, type UserVO } from '@/api/user'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: '' as string,
    user: null as UserVO | null,
  }),
  getters: {
    isLogin: (s) => !!s.token,
  },
  actions: {
    async login(dto: UserLoginDTO) {
      const res: any = await login({ loginType: 'password', ...dto })
      const tok = typeof res === 'string' ? res : (res?.data?.token ?? res?.token ?? '')
      if (tok) {
        this.token = tok
        localStorage.setItem('mall_token', tok)
      }
      await this.fetch()
      return res
    },
    async register(dto: UserLoginDTO) {
      return register(dto)
    },
    async fetch() {
      try {
        const u = await getUserInfo()
        this.user = (u as any)?.data ?? (u as any)?.user ?? u
      } catch {
        // ignore
      }
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('mall_token')
    },
  },
  persist: {
    key: 'mall_user_store',
    storage: localStorage,
    paths: ['token', 'user'],
  },
})
