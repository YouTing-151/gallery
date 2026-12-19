import { defineStore } from 'pinia'
import { authApi, notificationApi } from '../api'

// 登录状态与当前用户信息，token 存 localStorage
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    profile: null,
    unreadCount: 0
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
      this.unreadCount = 0
      localStorage.removeItem('token')
    },
    async loadUnread() {
      if (!this.token) { this.unreadCount = 0; return }
      try {
        const res = await notificationApi.unreadCount()
        this.unreadCount = Number(res.data) || 0
      } catch (e) { /* 未读角标失败不影响页面 */ }
    }
  }
})