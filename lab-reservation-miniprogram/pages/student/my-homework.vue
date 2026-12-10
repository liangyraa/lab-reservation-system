<template>
  <view class="container">
    <view v-if="loading" class="loading">
      <text>加载中...</text>
    </view>

    <view v-else-if="taskList.length === 0" class="empty">
      <text>暂无作业</text>
    </view>

    <view v-else class="list">
      <view v-for="item in taskList" :key="item.id" class="card">
        <view class="card-header">
          <text class="task-title">{{ item.title }}</text>
          <text class="status" :class="'status-' + getSubmitStatus(item.id)">
            {{ getSubmitText(item.id) }}
          </text>
        </view>

        <view class="card-body">
          <view class="info-row">
            <text class="label">发布教师：</text>
            <text class="value">{{ item.teacherName }}</text>
          </view>
          <view class="info-row">
            <text class="label">截止时间：</text>
            <text class="value" :class="isExpired(item.deadline) && getSubmitStatus(item.id) === 'NOT_SUBMITTED' ? 'expired' : ''">{{ item.deadline }}</text>
          </view>
          <view class="info-row">
            <text class="label">作业要求：</text>
            <text class="value">{{ item.description || '无' }}</text>
          </view>
          <view v-if="getSubmitStatus(item.id) === 'SUBMITTED'" class="info-row">
            <text class="label">提交时间：</text>
            <text class="value">{{ getSubmitTime(item.id) }}</text>
          </view>
          <view v-if="getReportByTaskId(item.id)?.status === 'REVIEWED'" class="info-row">
            <text class="label">得分：</text>
            <text class="value score">{{ getReportByTaskId(item.id)?.score }} 分</text>
          </view>
          <view v-if="getReportByTaskId(item.id)?.comment" class="info-row">
            <text class="label">教师评语：</text>
            <text class="value">{{ getReportByTaskId(item.id)?.comment }}</text>
          </view>
        </view>
      </view>
    </view>

    <CustomTabBar :active="2" />
  </view>
</template>

<script setup>
import CustomTabBar from '@/components/CustomTabBar/CustomTabBar.vue'
import { ref, onMounted, computed } from 'vue'
import request from '@/utils/request.js'

const taskList = ref([])
const myReports = ref([])
const loading = ref(false)

onMounted(() => {
  loadTasks()
  loadMyReports()
})

const loadTasks = async () => {
  loading.value = true
  try {
    const userInfo = uni.getStorageSync('userInfo')
    const className = userInfo?.className

    if (!className) {
      uni.showToast({
        title: '未获取到班级信息',
        icon: 'none'
      })
      return
    }

    const res = await request({
      url: `/api/report-tasks/class/${className}`,
      method: 'GET'
    })
    taskList.value = res || []
  } catch (error) {
    console.error('加载作业列表失败:', error)
  } finally {
    loading.value = false
  }
}

const loadMyReports = async () => {
  try {
    const res = await request({
      url: '/api/reports/my',
      method: 'GET'
    })
    myReports.value = res || []
  } catch (error) {
    console.error('加载我的报告失败:', error)
  }
}

const getReportByTaskId = (taskId) => {
  return myReports.value.find(report => report.taskId === taskId)
}

const getSubmitStatus = (taskId) => {
  const report = getReportByTaskId(taskId)
  const task = taskList.value.find(t => t.id === taskId)

  if (report) return 'SUBMITTED'
  if (task && isExpired(task.deadline)) return 'EXPIRED'
  return 'NOT_SUBMITTED'
}

const getSubmitText = (taskId) => {
  const report = getReportByTaskId(taskId)
  const task = taskList.value.find(t => t.id === taskId)

  if (report) {
    if (report.status === 'REVIEWED') return '已批改'
    if (report.status === 'PENDING') return '待批改'
    return '已提交'
  }

  if (task && isExpired(task.deadline)) return '已超时'
  return '未提交'
}

const isExpired = (deadline) => {
  if (!deadline) return false
  const deadlineTime = new Date(deadline).getTime()
  const now = new Date().getTime()
  return now > deadlineTime
}

const getSubmitTime = (taskId) => {
  const report = getReportByTaskId(taskId)
  return report?.submitTime || ''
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

.task-title {
  font-size: 32rpx;
  font-weight: bold;
  color: #333333;
  flex: 1;
}

.status {
  font-size: 24rpx;
  padding: 8rpx 20rpx;
  border-radius: 20rpx;
}

.status-SUBMITTED {
  background: #e8f5e9;
  color: #4caf50;
}

.status-NOT_SUBMITTED {
  background: #fff3e0;
  color: #ff9800;
}

.status-EXPIRED {
  background: #ffebee;
  color: #f44336;
}

.expired {
  color: #f44336;
  font-weight: bold;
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

.value.score {
  color: #1e90ff;
  font-weight: bold;
  font-size: 30rpx;
}
</style>
