import request from '@/utils/request.js'

export const getLabList = () => {
  return request({
    url: '/api/labs',
    method: 'GET'
  })
}

export const createReservation = (data) => {
  return request({
    url: '/api/reservations',
    method: 'POST',
    data
  })
}

export const getMyReservations = () => {
  return request({
    url: '/api/reservations/my',
    method: 'GET'
  })
}

export const cancelReservation = (id) => {
  return request({
    url: `/api/reservations/cancel/${id}`,
    method: 'POST'
  })
}

export const getAllReservations = () => {
  return request({
    url: '/api/reservations',
    method: 'GET'
  })
}

export const reviewReservation = (id, status, rejectReason) => {
  return request({
    url: '/api/reservations/review',
    method: 'POST',
    data: { id, status, rejectReason }
  })
}

export const exportApprovalForm = (id) => {
  const token = uni.getStorageSync('token')
  const baseUrl = 'http://192.168.46.61:8080'
  return `${baseUrl}/api/reservations/export-approval/${id}?token=${token}`
}

export const exportApprovalFormImage = (id) => {
  const token = uni.getStorageSync('token')
  const baseUrl = 'http://192.168.46.61:8080'
  return `${baseUrl}/api/reservations/export-approval-img/${id}?token=${token}`
}
