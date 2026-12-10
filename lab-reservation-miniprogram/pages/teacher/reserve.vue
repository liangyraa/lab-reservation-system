<template>
	<view class="container">
		<view class="date-selector">
			<picker mode="date" :value="selectedDate" :start="minDate" @change="onDateChange">
				<view class="picker-btn">
					<text class="icon">📅</text>
					<text>{{ selectedDate }}</text>
				</view>
			</picker>
		</view>

		<view v-if="loading" class="loading">
			<text>加载中...</text>
		</view>

		<view v-else-if="labList.length === 0" class="empty">
			<text>暂无实验室数据</text>
		</view>

		<view v-else class="lab-list">
			<view v-for="lab in labList" :key="lab.id" class="lab-card">
				<view class="lab-header">
					<text class="lab-id">实验室编号：{{ lab.id }}</text>
					<text class="lab-name">{{ lab.labName }}</text>
				</view>

				<view class="lab-info">
					<text>位置：{{ lab.location }}</text>
					<text>容量：{{ lab.capacity }}人</text>
					<text>状态：<text :class="getStatusClass(lab.useStatus)">{{ lab.useStatus }}</text></text>
					<text>开放时间：{{ lab.openTime }}</text>
				</view>

				<view class="time-slots">
					<view v-for="slot in lab.timeSlots" :key="slot.timeSlot" class="slot-item">
						<text class="slot-time">{{ slot.timeSlot }}</text>
						<text :class="slot.booked ? 'slot-booked' : slot.pending ? 'slot-pending' : 'slot-free'">
							{{ slot.booked ? '已预约' : slot.pending ? '申请中' : '空闲' }}
						</text>
						<button v-if="!slot.booked && !slot.pending" class="reserve-btn" @click="openReservation(lab, slot)">
							预约
						</button>
					</view>
				</view>
			</view>
		</view>

		<view v-if="showDialog" class="modal-mask" @click="closeDialog">
			<view class="modal-content" @click.stop>
				<view class="modal-header">
					<text class="modal-title">实验室预约</text>
					<text class="close-btn" @click="closeDialog">✕</text>
				</view>

				<view class="modal-body">
					<view class="form-item">
						<text class="label">实验室</text>
						<text class="value">{{ reservationForm.labName }}</text>
					</view>

					<view class="form-item">
						<text class="label">预约日期</text>
						<text class="value">{{ selectedDate }}</text>
					</view>

					<view class="form-item">
						<text class="label">时间段</text>
						<text class="value">{{ reservationForm.timeSlot }}</text>
					</view>

					<view class="form-item">
						<text class="label">实验用途</text>
						<textarea class="textarea" v-model="reservationForm.purpose" placeholder="请输入实验用途" maxlength="200" />
					</view>
				</view>

				<view class="modal-footer">
					<button class="cancel-btn" @click="closeDialog">取消</button>
					<button class="submit-btn" @click="submitReservation">提交预约</button>
				</view>
			</view>
		</view>

		<!-- 引入自定义导航，active="0" 代表当前是第一个 tab -->
		<CustomTabBar :active="0" />
	</view>
</template>

<script setup>
import CustomTabBar from '@/components/CustomTabBar/CustomTabBar.vue'
import { ref, onMounted } from 'vue'
import { getLabList, createReservation } from '@/api/reservation.js'
import request from '@/utils/request.js'

const labList = ref([])
const loading = ref(false)
const selectedDate = ref(new Date().toISOString().split('T')[0])
const minDate = selectedDate.value

const showDialog = ref(false)
const reservationForm = ref({
	labId: null,
	labName: '',
	timeSlot: '',
	startTime: '',
	endTime: '',
	purpose: ''
})

const timeSlotMap = {
	'08:00-10:00': { start: '08:00:00', end: '10:00:00' },
	'10:00-12:00': { start: '10:00:00', end: '12:00:00' },
	'14:00-16:00': { start: '14:00:00', end: '16:00:00' },
	'16:00-18:00': { start: '16:00:00', end: '18:00:00' },
	'19:00-21:00': { start: '19:00:00', end: '21:00:00' }
}

onMounted(() => {
	loadLabs()
})

const getStatusClass = (status) => {
	if (status === '空闲') return 'status-free'
	if (status === '待审批') return 'status-pending'
	if (status === '已预约') return 'status-busy'
	return ''
}

const loadLabs = async () => {
	loading.value = true
	try {
		const labs = await getLabList()

		const labsWithSlots = await Promise.all(
			labs.map(async (lab) => {
				try {
					const res = await request({
						url: `/api/labs/${lab.id}/timeslots`,
						method: 'GET',
						data: { date: selectedDate.value }
					})
					return res
				} catch (error) {
					return lab
				}
			})
		)

		labList.value = labsWithSlots
	} catch (error) {
		console.error('加载实验室失败:', error)
		uni.showToast({
			title: '加载失败',
			icon: 'none'
		})
	} finally {
		loading.value = false
	}
}

const onDateChange = (e) => {
	selectedDate.value = e.detail.value
	loadLabs()
}

const openReservation = (lab, slot) => {
	const timeInfo = timeSlotMap[slot.timeSlot]
	if (!timeInfo) return

	reservationForm.value = {
		labId: lab.id,
		labName: lab.labName,
		timeSlot: slot.timeSlot,
		startTime: `${selectedDate.value} ${timeInfo.start}`,
		endTime: `${selectedDate.value} ${timeInfo.end}`,
		purpose: ''
	}

	showDialog.value = true
}

const closeDialog = () => {
	showDialog.value = false
}

const submitReservation = async () => {
	if (!reservationForm.value.purpose.trim()) {
		uni.showToast({
			title: '请输入实验用途',
			icon: 'none'
		})
		return
	}

	try {
		await createReservation({
			labId: reservationForm.value.labId,
			reservationDate: selectedDate.value,
			startTime: reservationForm.value.startTime,
			endTime: reservationForm.value.endTime,
			purpose: reservationForm.value.purpose
		})

		uni.showToast({
			title: '预约成功',
			icon: 'success'
		})

		closeDialog()
		loadLabs()

	} catch (error) {
		console.error('预约失败:', error)
	}
}

const navTo = (url) => {
	uni.navigateTo({ url })
}

</script>

<style scoped>
.container {
	padding: 20rpx 20rpx 120rpx;
	background: #f5f5f5;
	min-height: 100vh;
	box-sizing: border-box;
}

.date-selector {
	background: #ffffff;
	border-radius: 15rpx;
	padding: 20rpx;
	margin-bottom: 20rpx;
	text-align: center;
}

.picker-btn {
	display: inline-flex;
	align-items: center;
	gap: 10rpx;
	padding: 15rpx 30rpx;
	background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
	color: #ffffff;
	border-radius: 10rpx;
	font-size: 28rpx;
}

.icon {
	font-size: 32rpx;
}

.loading, .empty {
	text-align: center;
	padding: 100rpx 0;
	color: #999999;
	font-size: 28rpx;
}

.lab-list {
	display: flex;
	flex-direction: column;
	gap: 20rpx;
}

.lab-card {
	background: #f0f8ff;
	border: 1rpx solid #d9ecff;
	border-radius: 15rpx;
	padding: 25rpx;
}

.lab-header {
	margin-bottom: 15rpx;
	padding-bottom: 15rpx;
	border-bottom: 1rpx solid #d9ecff;
}

.lab-id {
	display: block;
	font-size: 24rpx;
	color: #2563eb;
	font-weight: bold;
	margin-bottom: 8rpx;
}

.lab-name {
	display: block;
	font-size: 32rpx;
	color: #1e293b;
	font-weight: bold;
}

.lab-info {
	display: flex;
	flex-direction: column;
	gap: 10rpx;
	margin-bottom: 20rpx;
	font-size: 26rpx;
	color: #64748b;
}

.status-free {
	color: #22c55e;
	font-weight: bold;
}

.status-pending {
	color: #f59e0b;
	font-weight: bold;
}

.status-busy {
	color: #ef4444;
	font-weight: bold;
}

.time-slots {
	display: flex;
	flex-direction: column;
	gap: 12rpx;
}

.slot-item {
	display: flex;
	align-items: center;
	justify-content: space-between;
	padding: 15rpx 20rpx;
	background: #ffffff;
	border-radius: 10rpx;
	border: 1rpx solid #e2e8f0;
}

.slot-time {
	font-size: 26rpx;
	color: #475569;
	font-weight: 500;
	flex: 1;
}

.slot-free {
	font-size: 24rpx;
	color: #22c55e;
	margin: 0 20rpx;
}

.slot-booked {
	font-size: 24rpx;
	color: #ef4444;
	margin: 0 20rpx;
}

.slot-pending {
	font-size: 24rpx;
	color: #f59e0b;
	margin: 0 20rpx;
}

.reserve-btn {
	padding: 8rpx 25rpx;
	background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
	color: #ffffff;
	border-radius: 8rpx;
	font-size: 24rpx;
	border: none;
	height: auto;
	line-height: normal;
}

.modal-mask {
	position: fixed;
	top: 0;
	left: 0;
	right: 0;
	bottom: 0;
	background: rgba(0, 0, 0, 0.5);
	display: flex;
	align-items: center;
	justify-content: center;
	z-index: 1000;
}

.modal-content {
	width: 90%;
	max-width: 600rpx;
	background: #ffffff;
	border-radius: 20rpx;
	overflow: hidden;
}

.modal-header {
	display: flex;
	justify-content: space-between;
	align-items: center;
	padding: 30rpx;
	background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
	color: #ffffff;
}

.modal-title {
	font-size: 32rpx;
	font-weight: bold;
}

.close-btn {
	font-size: 40rpx;
	cursor: pointer;
}

.modal-body {
	padding: 30rpx;
}

.form-item {
	margin-bottom: 25rpx;
}

.label {
	display: block;
	font-size: 26rpx;
	color: #666666;
	margin-bottom: 10rpx;
}

.value {
	display: block;
	font-size: 28rpx;
	color: #333333;
	padding: 15rpx;
	background: #f5f5f5;
	border-radius: 8rpx;
}

.textarea {
	width: 100%;
	min-height: 150rpx;
	background: #f5f5f5;
	border-radius: 8rpx;
	padding: 15rpx;
	font-size: 28rpx;
	box-sizing: border-box;
}

.modal-footer {
	display: flex;
	gap: 20rpx;
	padding: 20rpx 30rpx 30rpx;
}

.cancel-btn, .submit-btn {
	flex: 1;
	height: 80rpx;
	border-radius: 10rpx;
	font-size: 30rpx;
	border: none;
}

.cancel-btn {
	background: #ffffff;
	color: #666666;
	border: 1rpx solid #ddd;
}

.submit-btn {
	background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
	color: #ffffff;
}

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

.tabbar-item {
	display: flex;
	flex-direction: column;
	align-items: center;
	gap: 4rpx;
}

.tabbar-item .icon {
	font-size: 40rpx;
}

.tabbar-item text:last-child {
	font-size: 22rpx;
	color: #666;
}
</style>
