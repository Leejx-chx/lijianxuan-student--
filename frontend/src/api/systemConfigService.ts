import request from './request'

export interface SystemConfigPayload {
  warningDays: number
  qualificationUploadFormats: string[]
  contractUploadFormats: string[]
  maxUploadSizeMb: number
  aiManualModeEnabled: boolean
}

export function fetchSystemConfig(): Promise<SystemConfigPayload> {
  return request.get<unknown, SystemConfigPayload>('/system/config')
}

export function updateSystemConfig(payload: SystemConfigPayload): Promise<SystemConfigPayload> {
  return request.put<unknown, SystemConfigPayload>('/system/config', payload)
}
