<template>
  <view class="container">
    <view class="tabs">
      <view
          class="tab"
          :class="{ active: currentTab === 'PENDING' }"
          @click="switchTab('PENDING')"
      >
        待审批
      </view>
      <view
          class="tab"
          :class="{ active: currentTab === 'APPROVED' }"
          @click="switchTab('APPROVED')"
      >
        已审批
      </view>
    </view>

    <view v-if="loading" class="loading">
      <text>加载中...</text>
    </view>

    <view v-else-if="reservationList.length === 0" class="empty">
      <text>暂无数据</text>
    </view>

    <view v-else class="list">
      <view
          v-for="item in reservationList"
          :key="item.id"
          class="card"
      >
        <view class="card-header">
          <text class="user-name">{{ item.userName }}</text>
          <text class="status" :class="'status-' + item.status">
            {{ getStatusText(item.status) }}
          </text>
        </view>

        <view class="card-body">
          <view class="info-row">
            <text class="label">实验室：</text>
            <text class="value">{{ item.labName }}</text>
          </view>
          <view class="info-row">
            <text class="label">预约日期：</text>
            <text class="value">{{ item.reservationDate }}</text>
          </view>
          <view class="info-row">
            <text class="label">使用时间：</text>
            <text class="value">{{ formatTime(item.startTime) }} - {{ formatTime(item.endTime) }}</text>
          </view>
          <view class="info-row">
            <text class="label">预约目的：</text>
            <text class="value">{{ item.purpose }}</text>
          </view>
          <view v-if="item.status === 'REJECTED'" class="info-row">
            <text class="label">拒绝原因：</text>
            <text class="value reject-reason">{{ item.rejectReason }}</text>
          </view>
        </view>

        <view v-if="currentTab === 'PENDING'" class="card-footer">
          <button class="reject-btn" @click="handleReject(item)">拒绝</button>
          <button class="approve-btn" @click="handleApprove(item.id)">通过</button>
        </view>
      </view>
    </view>
    <CustomTabBar :active="0" />
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAllReservations, reviewReservation } from '@/api/reservation.js'

const currentTab = ref('PENDING')
const reservationList = ref([])
const loading = ref(false)

onMounted(() => {
  loadReservations()
})

const loadReservations = async () => {
  loading.value = true
  try {
    const allReservations = await getAllReservations()

    if (currentTab.value === 'PENDING') {
      reservationList.value = allReservations.filter(item => item.status === 'PENDING')
    } else {
      reservationList.value = allReservations.filter(item =>
          item.status === 'APPROVED' || item.status === 'REJECTED'
      )
    }
  } catch (error) {
    console.error('加载预约列表失败:', error)
  } finally {
    loading.value = false
  }
}

const switchTab = (tab) => {
  currentTab.value = tab
  loadReservations()
}

const getStatusText = (status) => {
  const map = {
    'PENDING': '待审批',
    'APPROVED': '已通过',
    'REJECTED': '已拒绝'
  }
  return map[status] || status
}

const formatTime = (time) => {
  if (!time) return ''
  return time.split(' ')[1]?.substring(0, 5) || ''
}

const handleApprove = async (id) => {
  uni.showModal({
    title: '提示',
    content: '确定要通过此预约吗？',
    success: async (res) => {
      if (res.confirm) {
        try {
          await reviewReservation(id, 1, null)

          uni.showToast({
            title: '审批成功',
            icon: 'success'
          })

          loadReservations()

        } catch (error) {
          console.error('审批失败:', error)
        }
      }
    }
  })
}

const handleReject = (item) => {
  uni.showModal({
    title: '拒绝预约',
    editable: true,
    placeholderText: '请输入拒绝原因',
    success: async (res) => {
      if (res.confirm) {
        if (!res.content || !res.content.trim()) {
          uni.showToast({
            title: '请输入拒绝原因',
            icon: 'none'
          })
          return
        }

        try {
          await reviewReservation(item.id, 2, res.content)

          uni.showToast({
            title: '已拒绝',
            icon: 'success'
          })

          loadReservations()

        } catch (error) {
          console.error('拒绝失败:', error)
        }
      }
    }
  })
}

</script>

<style scoped>
.container {
  padding: 20rpx 20rpx 120rpx;
  background: #f5f5f5;
  min-height: 100vh;
  box-sizing: border-box;
}

.tabs {
  display: flex;
  background: #ffffff;
  border-radius: 20rpx;
  padding: 10rpx;
  margin-bottom: 20rpx;
}

.tab {
  flex: 1;
  text-align: center;
  padding: 20rpx 0;
  font-size: 28rpx;
  color: #666666;
  border-radius: 10rpx;
}

.tab.active {
  background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
  color: #ffffff;
  font-weight: bold;
}

.loading, .empty {
  text-align: center;
  padding: 100rpx 0;
  color: #999999;
  font-size: 28rpx;
}

.list {
  padding-bottom: 20rpx;
}

.card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 30rpx;
  margin-bottom: 20rpx;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20rpx;
  padding-bottom: 20rpx;
  border-bottom: 1rpx solid #f0f0f0;
}

.user-name {
  font-size: 32rpx;
  font-weight: bold;
  color: #333333;
}

.status {
  font-size: 24rpx;
  padding: 8rpx 20rpx;
  border-radius: 20rpx;
}

.status-PENDING {
  background: #fff3e0;
  color: #ff9800;
}

.status-APPROVED {
  background: #e8f5e9;
  color: #4caf50;
}

.status-REJECTED {
  background: #ffebee;
  color: #f44336;
}

.card-body {
  margin-bottom: 20rpx;
}

.info-row {
  display: flex;
  margin-bottom: 15rpx;
  font-size: 26rpx;
}

.label {
  color: #999999;
  min-width: 160rpx;
}

.value {
  color: #333333;
  flex: 1;
}

.value.reject-reason {
  color: #f44336;
}

.card-footer {
  display: flex;
  gap: 20rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid #f0f0f0;
}

.reject-btn, .approve-btn {
  flex: 1;
  height: 70rpx;
  border-radius: 10rpx;
  font-size: 28rpx;
  border: none;
}

.reject-btn {
  background: #ffffff;
  color: #f44336;
  border: 1rpx solid #f44336;
}

.approve-btn {
  background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
  color: #ffffff;
}

.reject-btn:active {
  background: #ffebee;
}

.approve-btn:active {
  opacity: 0.8;
}
</style>
