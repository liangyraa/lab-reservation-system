<template>
  <view class="custom-tabbar">
    <view
        class="tab-item"
        v-for="(item, index) in tabList"
        :key="index"
        :class="{ active: active === index }"
        @click="switchTab(item)"
    >
      <text class="icon">{{ item.icon }}</text>
      <text class="text">{{ item.text }}</text>
    </view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'

const props = defineProps({
  active: {
    type: Number,
    default: 0
  }
})

const tabList = ref([])

onMounted(() => {
  const userInfo = uni.getStorageSync('userInfo')
  const role = userInfo?.role

  if (role === 'TEACHER') {
    tabList.value = [
      { text: '预约', icon: '📅', url: '/pages/teacher/reserve' },
      { text: '我的预约', icon: '📋', url: '/pages/teacher/my-reservations' },
      { text: '我的', icon: '👤', url: '/pages/profile/profile' }
    ]
  } else if (role === 'ADMIN') {
    tabList.value = [
      { text: '预约审批', icon: '✅', url: '/pages/admin/approval' },
      { text: '我的', icon: '👤', url: '/pages/profile/profile' }
    ]
  } else {
    tabList.value = [
      { text: '预约', icon: '📅', url: '/pages/student/reserve' },
      { text: '我的预约', icon: '📋', url: '/pages/student/my-reservations' },
      { text: '我的作业', icon: '📝', url: '/pages/student/my-homework' },
      { text: '我的', icon: '👤', url: '/pages/profile/profile' }
    ]
  }
})

const switchTab = (item) => {
  // 使用 redirectTo 替代 switchTab，因为去掉了原生 tabBar 配置
  uni.redirectTo({
    url: item.url
  })
}
</script>

<style scoped>
.custom-tabbar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: 100rpx;
  background: #ffffff;
  border-top: 1rpx solid #eee;
  display: flex;
  align-items: center;
  justify-content: space-around;
  padding-bottom: env(safe-area-inset-bottom);
  z-index: 999;
}

.tab-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4rpx;
  flex: 1;
  height: 100%;
}

.tab-item .icon {
  font-size: 40rpx;
}

.tab-item .text {
  font-size: 22rpx;
  color: #999;
}

.tab-item.active .text {
  color: #1e90ff;
  font-weight: bold;
}
</style>
