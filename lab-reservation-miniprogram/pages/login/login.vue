<template>
  <view class="login-container">
    <view class="login-card">
      <view class="login-header">
        <text class="title">开放实验室预约系统</text>
        <text class="subtitle">欢迎登录</text>
      </view>

      <view class="login-form">
        <view class="form-item">
          <input
              class="input"
              v-model="loginForm.username"
              placeholder="请输入用户名"
              placeholder-class="placeholder"
          />
        </view>

        <view class="form-item">
          <input
              class="input"
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              placeholder-class="placeholder"
          />
        </view>

        <button class="login-btn" @click="handleLogin">登录</button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { login } from '@/api/auth.js'

const loginForm = ref({
  username: '',
  password: ''
})

const handleLogin = async () => {
  if (!loginForm.value.username || !loginForm.value.password) {
    uni.showToast({
      title: '请输入用户名和密码',
      icon: 'none'
    })
    return
  }

  try {
    const res = await login(loginForm.value)

    uni.setStorageSync('token', res.token)
    uni.setStorageSync('userInfo', res)

    uni.showToast({
      title: '登录成功',
      icon: 'success'
    })

    setTimeout(() => {
      redirectByRole(res.role)
    }, 1500)

  } catch (error) {
    console.error('登录失败:', error)
  }
}

const redirectByRole = (role) => {
	if (role === 'STUDENT') {
		uni.reLaunch({
			url: '/pages/student/reserve'
		})
	} else if (role === 'TEACHER') {
		uni.reLaunch({
			url: '/pages/teacher/reserve'
		})
	} else if (role === 'ADMIN') {
		uni.reLaunch({
			url: '/pages/admin/approval'
		})
	} else if (role === 'SCAN_ADMIN') {
		uni.reLaunch({
			url: '/pages/scan-admin/scan'
		})
	}
}

</script>

<style scoped>
.login-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #0052d9 0%, #003ba5 50%, #002a7a 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40rpx;
}

.login-card {
  width: 100%;
  max-width: 600rpx;
  background: #ffffff;
  border-radius: 24rpx;
  padding: 60rpx 40rpx;
  box-shadow: 0 20rpx 60rpx rgba(0, 0, 0, 0.15);
}

.login-header {
  text-align: center;
  margin-bottom: 50rpx;
}

.title {
  font-size: 40rpx;
  font-weight: bold;
  color: #0052d9;
  display: block;
  margin-bottom: 15rpx;
}

.subtitle {
  font-size: 26rpx;
  color: #999999;
}

.login-form {
  width: 100%;
}

.form-item {
  margin-bottom: 25rpx;
}

.input {
  width: 100%;
  height: 80rpx;
  background: #f5f5f5;
  border-radius: 10rpx;
  padding: 0 25rpx;
  font-size: 28rpx;
  box-sizing: border-box;
}

.placeholder {
  color: #999999;
}

.login-btn {
  width: 100%;
  height: 80rpx;
  background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
  color: #ffffff;
  border-radius: 10rpx;
  font-size: 30rpx;
  font-weight: bold;
  margin-top: 30rpx;
  border: none;
}

.login-btn:active {
  opacity: 0.8;
}
</style>
