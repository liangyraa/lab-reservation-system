import request from '@/utils/request.js'

const BASE_URL = 'http://192.168.46.61:8080'

export const login = (data) => {
    return request({
        url: '/api/auth/login',
        method: 'POST',
        data: data
    })
}

export function logout() {
    uni.removeStorageSync('token')
    uni.removeStorageSync('userInfo')

    uni.reLaunch({
        url: '/pages/login/login'
    })
}
