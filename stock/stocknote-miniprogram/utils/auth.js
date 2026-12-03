const ACCESS_KEY = 'stocknote_access'
const REFRESH_KEY = 'stocknote_refresh'

function getAccess() { return wx.getStorageSync(ACCESS_KEY) || '' }
function getRefresh() { return wx.getStorageSync(REFRESH_KEY) || '' }
function setTokens(data) {
  if (data && data.accessToken) wx.setStorageSync(ACCESS_KEY, data.accessToken)
  if (data && data.refreshToken) wx.setStorageSync(REFRESH_KEY, data.refreshToken)
}
function clear() {
  wx.removeStorageSync(ACCESS_KEY)
  wx.removeStorageSync(REFRESH_KEY)
}
function isLogin() { return !!getAccess() }

module.exports = { getAccess, getRefresh, setTokens, clear, isLogin }
