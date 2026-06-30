import { defineStore } from 'pinia'
import { adminLogin, adminInfo } from '@/api/admin'

export const useAdminStore = defineStore('admin', {
  state: () => ({
    token: '',
    user: null as any,
  }),
  getters: {
    isLogin: (s) => !!s.token,
  },
  actions: {
    async login(username: string, password: string) {
      const res: any = await adminLogin(username, password)
      const tok = typeof res === 'string' ? res : (res?.data?.token ?? res?.token ?? '')
      if (tok) {
        this.token = tok
        localStorage.setItem('admin_token', tok)
      }
      try {
        this.user = await adminInfo()
      } catch {}
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('admin_token')
    },
  },
  persist: {
    key: 'mall_admin_store',
    storage: localStorage,
    paths: ['token', 'user'],
  },
})
