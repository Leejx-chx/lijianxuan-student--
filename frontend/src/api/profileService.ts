import request from './request'

export interface UserProfile {
  userId: string
  username: string
  realName: string
  phone: string | null
  email: string | null
  userType: string
  accountStatus: string
  supplierId: string | null
}

export interface UpdateProfilePayload {
  realName: string
  phone?: string
  email?: string
}

export interface ChangePasswordPayload {
  oldPassword: string
  newPassword: string
}

export function fetchMyProfile(): Promise<UserProfile> {
  return request.get<unknown, UserProfile>('/profile/me')
}

export function updateMyProfile(payload: UpdateProfilePayload): Promise<UserProfile> {
  return request.put<unknown, UserProfile>('/profile/me', payload)
}

export function changeMyPassword(payload: ChangePasswordPayload): Promise<boolean> {
  return request.put<unknown, boolean>('/profile/me/password', payload)
}
