export default interface NotificationDto {
  id: number
  message: string
  ucId: number
  destineType: string
  createdAt: string
  isRead: boolean
  recipientId?: number
  evaluationId?: number
  notificationType?: string
  ucName: string
}
