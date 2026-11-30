import { defineStore } from 'pinia'
import { authApi } from '../api'

// 登录状态与当前用户信息，token 存 localStorage
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    profile: null
  }),
  getters: {
    isLogin: (s) => !!s.token,
    roleCode: (s) => s.profile?.role || '',
    isStaff: (s) => ['blogger', 'admin', 'service'].includes(s.profile?.role)
  },
  actions: {
    async login(form) {
      const res = await authApi.login(form)
      this.token = res.data.token
      localStorage.setItem('token', this.token)
      this.profile = res.data
      return res.data
    },
    async loadProfile() {
      if (!this.token) return
      const res = await authApi.me()
      this.profile = res.data
    },
    async logout() {
      try { await authApi.logout() } catch (e) { /* 忽略 */ }
      this.token = ''
      this.profile = null
      localStorage.removeItem('token')
    }
  }
})