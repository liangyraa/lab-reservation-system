<template>
  <view class="container">
    <view v-if="loading" class="loading">
      <text>加载中...</text>
    </view>

    <view v-else-if="reservationList.length === 0" class="empty">
      <text>暂无预约记录</text>
    </view>

    <view v-else class="list">
      <view
          v-for="item in reservationList"
          :key="item.id"
          class="card"
      >
        <view class="card-header">
          <text class="lab-name">{{ item.labName }}</text>
          <text class="status" :class="'status-' + item.status">
            {{ getStatusText(item.status) }}
          </text>
        </view>

        <view class="card-body">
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
            <text class="value reject">{{ item.rejectReason }}</text>
          </view>
        </view>

        <view v-if="item.status === 'PENDING'" class="card-footer">
          <button class="cancel-btn" @click="handleCancel(item.id)">取消预约</button>
        </view>

        <view v-if="item.status === 'APPROVED'" class="card-footer">
          <button class="export-btn" @click="handleExport(item.id)">查看审批单</button>
        </view>
      </view>
    </view>

    <CustomTabBar :active="1" />
  </view>
</template>

<script setup>
import CustomTabBar from '@/components/CustomTabBar/CustomTabBar.vue'
import { ref, onMounted } from 'vue'
import { getMyReservations, cancelReservation, exportApprovalForm } from '@/api/reservation.js'

const reservationList = ref([])
const loading = ref(false)

onMounted(() => {
  loadReservations()
})

const loadReservations = async () => {
  loading.value = true
  try {
    reservationList.value = await getMyReservations()
  } catch (error) {
    console.error('加载预约列表失败:', error)
  } finally {
    loading.value = false
  }
}

const getStatusText = (status) => {
  const map = {
    'PENDING': '待审批',
    'APPROVED': '已通过',
    'REJECTED': '已拒绝',
    'CANCELLED': '已取消'
  }
  return map[status] || status
}

const formatTime = (time) => {
  if (!time) return ''
  return time.split(' ')[1]?.substring(0, 5) || ''
}

const handleCancel = async (id) => {
  uni.showModal({
    title: '提示',
    content: '确定要取消此预约吗？',
    success: async (res) => {
      if (res.confirm) {
        try {
          await cancelReservation(id)

          uni.showToast({
            title: '取消成功',
            icon: 'success'
          })

          loadReservations()

        } catch (error) {
          console.error('取消失败:', error)
        }
      }
    }
  })
}

const handleExport = (id) => {
  uni.showLoading({ title: '加载中...' })
  const exportUrl = exportApprovalForm(id)

  uni.downloadFile({
    url: exportUrl,
    success: (res) => {
      uni.hideLoading()
      if (res.statusCode === 200) {
        uni.openDocument({
          filePath: res.tempFilePath,
          fileType: 'pdf',
          showMenu: true,
          success: () => {
            console.log('打开成功')
          },
          fail: (err) => {
            uni.showToast({ title: '打开失败', icon: 'none' })
            console.error(err)
          }
        })
      }
    },
    fail: (err) => {
      uni.hideLoading()
      uni.showToast({ title: '加载失败', icon: 'none' })
      console.error('下载错误:', err)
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

.lab-name {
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

.status-CANCELLED {
  background: #f5f5f5;
  color: #999999;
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

.value.reject {
  color: #f44336;
}

.card-footer {
  padding-top: 20rpx;
  border-top: 1rpx solid #f0f0f0;
}

.cancel-btn {
  width: 100%;
  height: 70rpx;
  background: #ffffff;
  color: #f44336;
  border: 1rpx solid #f44336;
  border-radius: 10rpx;
  font-size: 28rpx;
}

.cancel-btn:active {
  background: #ffebee;
}

.export-btn {
  width: 100%;
  height: 70rpx;
  background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
  color: #ffffff;
  border: none;
  border-radius: 10rpx;
  font-size: 28rpx;
}

.export-btn:active {
  opacity: 0.8;
}
</style>
