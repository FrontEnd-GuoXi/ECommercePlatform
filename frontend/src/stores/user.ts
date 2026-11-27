import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { loginApi, registerApi, logoutApi, type LoginData } from '@/api/user'

export interface UserInfo {
  id: number
  username: string
  phone: string
  avatar: string
}

const TOKEN_KEY = 'fc_token'
const REFRESH_KEY = 'fc_refresh_token'
const USER_KEY = 'fc_user_info'

/** 手机号脱敏：138****8888 */
function maskPhone(phone: string) {
  if (!phone || phone.length < 7) return phone || ''
  return phone.slice(0, 3) + '****' + phone.slice(-4)
}

function buildAvatar(name: string) {
  return `https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=${encodeURIComponent(
    `cute cartoon e-commerce user avatar, ${name}`
  )}&image_size=square`
}

function loadUserInfo(): UserInfo | null {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? (JSON.parse(raw) as UserInfo) : null
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref<string | null>(localStorage.getItem(TOKEN_KEY))
  const refreshToken = ref<string | null>(localStorage.getItem(REFRESH_KEY))
  const userInfo = ref<UserInfo | null>(loadUserInfo())

  const isLogin = computed(() => !!token.value)

  /** 登录/注册成功后共用：写入 token 与用户信息到内存与 localStorage */
  function applyLoginData(data: LoginData) {
    token.value = data.token
    refreshToken.value = data.refreshToken
    userInfo.value = {
      id: data.userId,
      username: data.username,
      phone: maskPhone(data.phone),
      avatar: buildAvatar(data.username)
    }
    localStorage.setItem(TOKEN_KEY, data.token)
    localStorage.setItem(REFRESH_KEY, data.refreshToken)
    localStorage.setItem(USER_KEY, JSON.stringify(userInfo.value))
  }

  /** 调用后端登录接口并写入本地状态 */
  async function login(account: string, password: string) {
    applyLoginData(await loginApi({ account, password }))
  }

  /** 调用后端注册接口；注册成功后端直接下发登录态 */
  async function register(username: string, password: string, phone: string) {
    applyLoginData(await registerApi({ username, password, phone }))
  }

  /** 调后端登出接口并清理本地登录态 */
  async function logout() {
    if (refreshToken.value) {
      try {
        await logoutApi(refreshToken.value)
      } catch {
        // 后端登出失败不阻塞本地清理
      }
    }
    clearLocal()
  }

  /** 仅清理本地登录态（用于 token 失效等场景） */
  function clearLocal() {
    token.value = null
    refreshToken.value = null
    userInfo.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(REFRESH_KEY)
    localStorage.removeItem(USER_KEY)
  }

  return { token, refreshToken, userInfo, isLogin, login, register, logout, clearLocal }
})
