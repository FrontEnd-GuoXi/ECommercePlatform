import request from '@/utils/request'

/** 登录请求参数，对应后端 LoginDTO */
export interface LoginParams {
  /** 登录账号：用户名或手机号 */
  account: string
  password: string
}

/** 登录响应数据，对应后端 LoginVO */
export interface LoginData {
  token: string
  refreshToken: string
  userId: number
  username: string
  phone: string
}

/** 注册请求参数，对应后端 RegisterDTO */
export interface RegisterParams {
  username: string
  password: string
  phone: string
}

/**
 * 用户登录
 * POST /api/user/login
 */
export function loginApi(params: LoginParams) {
  return request.post<unknown, LoginData>('/user/login', params)
}

/**
 * 用户注册
 * POST /api/user/register
 * 注册成功后后端直接下发登录态，返回结构与登录一致
 */
export function registerApi(params: RegisterParams) {
  return request.post<unknown, LoginData>('/user/register', params)
}

/**
 * 用户登出
 * POST /api/user/logout
 */
export function logoutApi(refreshToken: string) {
  return request.post<unknown, void>('/user/logout', { refreshToken })
}
