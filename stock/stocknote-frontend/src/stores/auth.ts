import { defineStore } from 'pinia'

const ACCESS_KEY = 'stocknote_access'
const REFRESH_KEY = 'stocknote_refresh'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    accessToken: localStorage.getItem(ACCESS_KEY) || '',
    refreshToken: localStorage.getItem(REFRESH_KEY) || ''
  }),
  actions: {
    setTokens(accessToken: string, refreshToken: string) {
      this.accessToken = accessToken
      this.refreshToken = refreshToken
      localStorage.setItem(ACCESS_KEY, accessToken)
      localStorage.setItem(REFRESH_KEY, refreshToken)
    },
    setAccessToken(accessToken: string) {
      this.accessToken = accessToken
      localStorage.setItem(ACCESS_KEY, accessToken)
    },
    setToken(token: string) {
      this.setAccessToken(token)
    },
    logout() {
      this.accessToken = ''
      this.refreshToken = ''
      localStorage.removeItem(ACCESS_KEY)
      localStorage.removeItem(REFRESH_KEY)
    }
  }
})
