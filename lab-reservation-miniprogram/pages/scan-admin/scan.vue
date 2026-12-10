<template>
  <view class="container">
    <view class="header">
      <text class="title">扫码验证</text>
      <text class="subtitle">扫描学生预约二维码</text>
    </view>

    <view class="scan-area">
      <view v-if="!scanResult" class="scan-placeholder">
        <button class="scan-btn" @click="startScan">开始扫码</button>
        <text class="tip">点击按钮扫描二维码</text>
      </view>

      <view v-else class="result-card" :class="scanResult.valid ? 'success' : 'fail'">
        <view class="result-header">
          <text class="result-icon">{{ scanResult.valid ? '✓' : '✗' }}</text>
          <text class="result-title">{{ scanResult.valid ? '验证通过' : '验证失败' }}</text>
        </view>

        <view class="result-body">
          <view class="info-item">
            <text class="label">验证结果：</text>
            <text class="value">{{ scanResult.message }}</text>
          </view>
          <view v-if="scanResult.userName" class="info-item">
            <text class="label">预约人：</text>
            <text class="value">{{ scanResult.userName }}</text>
          </view>
          <view v-if="scanResult.labName" class="info-item">
            <text class="label">实验室：</text>
            <text class="value">{{ scanResult.labName }}</text>
          </view>
          <view v-if="scanResult.timeRange" class="info-item">
            <text class="label">预约时间：</text>
            <text class="value">{{ scanResult.timeRange }}</text>
          </view>
          <view v-if="scanResult.purpose" class="info-item">
            <text class="label">预约目的：</text>
            <text class="value">{{ scanResult.purpose }}</text>
          </view>
        </view>

        <button class="rescan-btn" @click="resetScan">继续扫码</button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import request from '@/utils/request.js'

const scanResult = ref(null)

const startScan = () => {
  uni.scanCode({
    onlyFromCamera: true,
    scanType: ['qrCode'],
    success: async (res) => {
      console.log('扫码结果:', res.result)
      await verifyQRCode(res.result)
    },
    fail: (err) => {
      console.error('扫码失败:', err)
      uni.showToast({
        title: '扫码失败',
        icon: 'none'
      })
    }
  })
}

const verifyQRCode = async (qrContent) => {
  uni.showLoading({ title: '验证中...' })

  try {
    const result = await request({
      url: '/api/scan/verify',
      method: 'POST',
      data: { qrContent }
    })

    scanResult.value = result
    uni.hideLoading()
  } catch (error) {
    uni.hideLoading()
    console.error('验证失败:', error)
    uni.showToast({
      title: error.message || '验证失败',
      icon: 'none'
    })
  }
}

const resetScan = () => {
  scanResult.value = null
  setTimeout(() => {
    startScan()
  }, 300)
}
</script>

<style scoped>
.container {
  min-height: 100vh;
  background: linear-gradient(135deg, #0052d9 0%, #003ba5 100%);
  padding: 40rpx;
}

.header {
  text-align: center;
  margin-bottom: 60rpx;
}

.title {
  font-size: 48rpx;
  font-weight: bold;
  color: #ffffff;
  display: block;
  margin-bottom: 10rpx;
}

.subtitle {
  font-size: 26rpx;
  color: rgba(255, 255, 255, 0.8);
}

.scan-area {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 60rpx 40rpx;
  box-shadow: 0 10rpx 40rpx rgba(0, 0, 0, 0.1);
}

.scan-placeholder {
  text-align: center;
  padding: 100rpx 0;
}

.scan-btn {
  width: 300rpx;
  height: 80rpx;
  background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
  color: #ffffff;
  border-radius: 10rpx;
  font-size: 30rpx;
  font-weight: bold;
  margin-bottom: 30rpx;
  border: none;
}

.scan-btn:active {
  opacity: 0.8;
}

.tip {
  font-size: 26rpx;
  color: #999999;
  display: block;
}

.result-card {
  border-radius: 15rpx;
  overflow: hidden;
}

.result-card.success {
  background: #e8f5e9;
  border: 2rpx solid #4caf50;
}

.result-card.fail {
  background: #ffebee;
  border: 2rpx solid #f44336;
}

.result-header {
  padding: 30rpx;
  text-align: center;
}

.result-icon {
  font-size: 80rpx;
  font-weight: bold;
  display: block;
  margin-bottom: 10rpx;
}

.success .result-icon {
  color: #4caf50;
}

.fail .result-icon {
  color: #f44336;
}

.result-title {
  font-size: 36rpx;
  font-weight: bold;
  display: block;
}

.success .result-title {
  color: #2e7d32;
}

.fail .result-title {
  color: #c62828;
}

.result-body {
  padding: 30rpx;
  background: rgba(255, 255, 255, 0.5);
}

.info-item {
  display: flex;
  margin-bottom: 20rpx;
  font-size: 28rpx;
}

.label {
  color: #666666;
  min-width: 160rpx;
}

.value {
  color: #333333;
  flex: 1;
}

.rescan-btn {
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

.rescan-btn:active {
  opacity: 0.8;
}
</style>
