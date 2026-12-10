<template>
  <view class="container">
    <view class="header">
      <view class="avatar">
        <text class="avatar-text">{{ userInfo.name ? userInfo.name.charAt(0) : 'U' }}</text>
      </view>
      <view class="user-info">
        <text class="name">{{ userInfo.name || userInfo.username }}</text>
        <text class="role">{{ getRoleText(userInfo.role) }}</text>
      </view>
    </view>

    <view class="info-list">
      <view class="info-item">
        <text class="label">用户名</text>
        <text class="value">{{ userInfo.username }}</text>
      </view>

      <view class="info-item">
        <text class="label">姓名</text>
        <text class="value">{{ userInfo.name || '未设置' }}</text>
      </view>

      <view class="info-item">
        <text class="label">角色</text>
        <text class="value">{{ getRoleText(userInfo.role) }}</text>
      </view>

      <view class="info-item" v-if="userInfo.phone">
        <text class="label">手机号</text>
        <text class="value">{{ userInfo.phone }}</text>
      </view>

      <view class="info-item" v-if="userInfo.email">
        <text class="label">邮箱</text>
        <text class="value">{{ userInfo.email }}</text>
      </view>

      <view class="info-item" v-if="userInfo.className">
        <text class="label">班级</text>
        <text class="value">{{ userInfo.className }}</text>
      </view>
    </view>

    <button class="logout-btn" @click="handleLogout">退出登录</button>

    <CustomTabBar :active="activeIndex" />
  </view>
</template>

<script setup>
import CustomTabBar from '@/components/CustomTabBar/CustomTabBar.vue'
import { ref, onMounted, computed } from 'vue'
import { logout } from '@/api/auth.js'

const userInfo = ref({})

onMounted(() => {
  const info = uni.getStorageSync('userInfo')
  if (info) {
    userInfo.value = info
  }
})

const activeIndex = computed(() => {
  const role = userInfo.value?.role
  if (role === 'ADMIN') {
    return 1
  } else if (role === 'TEACHER') {
    return 2
  }
  return 3
})

const getRoleText = (role) => {
  const map = {
    'ADMIN': '管理员',
    'TEACHER': '教师',
    'STUDENT': '学生'
  }
  return map[role] || role
}

const handleLogout = () => {
  uni.showModal({
    title: '提示',
    content: '确定要退出登录吗？',
    success: (res) => {
      if (res.confirm) {
        logout()
      }
    }
  })
}
</script>

<style scoped>
.container {
  min-height: 100vh;
  background: #f5f5f5;
  padding: 0 0 120rpx;
}

.header {
  background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
  padding: 80rpx 40rpx 60rpx;
  display: flex;
  align-items: center;
}

.avatar {
  width: 120rpx;
  height: 120rpx;
  border-radius: 50%;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 30rpx;
}

.avatar-text {
  font-size: 48rpx;
  font-weight: bold;
  color: #1e90ff;
}

.user-info {
  flex: 1;
}

.name {
  font-size: 36rpx;
  font-weight: bold;
  color: #ffffff;
  display: block;
  margin-bottom: 10rpx;
}

.role {
  font-size: 26rpx;
  color: rgba(255, 255, 255, 0.8);
}

.info-list {
  background: #ffffff;
  margin: 20rpx;
  border-radius: 20rpx;
  overflow: hidden;
}

.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 30rpx;
  border-bottom: 1rpx solid #f0f0f0;
}

.info-item:last-child {
  border-bottom: none;
}

.label {
  font-size: 28rpx;
  color: #666666;
}

.value {
  font-size: 28rpx;
  color: #333333;
}

.logout-btn {
  width: calc(100% - 40rpx);
  margin: 40rpx 20rpx;
  height: 88rpx;
  background: #ffffff;
  color: #f44336;
  border: 1rpx solid #f44336;
  border-radius: 10rpx;
  font-size: 32rpx;
}

.logout-btn:active {
  background: #ffebee;
}
</style>
