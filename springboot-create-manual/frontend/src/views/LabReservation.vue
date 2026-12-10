<template>
  <div class="lab-reservation-container">
    <el-card class="mb-20">
      <template #header>
        <div class="card-header">
          <span>实验室资源查看</span>
          <el-date-picker
              v-model="selectedDate"
              type="date"
              placeholder="选择日期"
              value-format="YYYY-MM-DD"
              :disabled-date="disabledDate"
              @change="loadLabs"
          />
        </div>
      </template>

      <div v-loading="labLoading" class="lab-grid">
        <div v-if="labList.length === 0" class="empty-text">暂无实验室数据</div>
        <div v-else class="lab-card" v-for="lab in labList" :key="lab.id">
          <div class="lab-card-header">
            <div class="lab-id">实验室编号：{{ lab.id }}</div>
            <div class="lab-name">名称：{{ lab.labName }}</div>
          </div>
          <div class="lab-card-body">
            <div class="lab-info-item">位置：{{ lab.location }}</div>
            <div class="lab-info-item">容量：{{ lab.capacity }}人</div>
            <div class="lab-info-item">
              状态：<span :class="lab.useStatus === '空闲' ? 'status-free' : lab.useStatus === '待审批' ? 'status-pending' : 'status-busy'">
                {{ lab.useStatus }}
              </span>
            </div>
            <div class="lab-info-item">开放时间：{{ lab.openTime }}</div>
          </div>
          <div class="lab-card-footer">
            <div class="time-slots-grid">
              <div v-for="slot in lab.timeSlots" :key="slot.timeSlot" class="slot-item">
                <span class="slot-time">{{ slot.timeSlot }}</span>
                <span :class="slot.booked ? 'slot-booked' : slot.pending ? 'slot-pending' : 'slot-free'">
                  {{ slot.booked ? '已预约' : slot.pending ? '申请中' : '空闲' }}
                </span>
                <el-button
                  v-if="!slot.booked && !slot.pending"
                  type="primary"
                  size="small"
                  @click="openReservationDialog(lab, slot)"
                >
                  预约
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" title="实验室预约" width="500px">
      <el-form :model="reservationForm" label-width="100px">
        <el-form-item label="实验室">
          <el-input v-model="reservationForm.labName" disabled />
        </el-form-item>
        <el-form-item label="预约日期">
          <el-date-picker
              v-model="reservationForm.date"
              type="date"
              placeholder="选择日期"
              value-format="YYYY-MM-DD"
              :disabled-date="disabledDate"
              style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="时间段">
          <el-input v-model="reservationForm.timeSlot" disabled />
        </el-form-item>
        <el-form-item label="实验用途" prop="purpose">
          <el-input v-model="reservationForm.purpose" type="textarea" :rows="3" placeholder="请输入实验用途" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReservation">提交预约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'

const labList = ref([])
const labLoading = ref(false)
const selectedDate = ref(new Date().toISOString().split('T')[0])

const dialogVisible = ref(false)
const reservationForm = reactive({
  labId: null,
  labName: '',
  date: '',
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

const disabledDate = (time) => {
  return time.getTime() < new Date(new Date().setHours(0, 0, 0, 0)).getTime()
}

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

const loadLabs = async () => {
  labLoading.value = true
  try {
    const response = await axios.get('/api/labs')
    if (response.data.code === 200) {
      const labs = response.data.data || []
      const labsWithTimeSlots = await Promise.all(
          labs.map(async lab => {
            const timeResponse = await axios.get(`/api/labs/${lab.id}/timeslots`, {
              params: { date: selectedDate.value }
            })
            return timeResponse.data.code === 200 ? timeResponse.data.data : lab
          })
      )
      labList.value = labsWithTimeSlots
    }
  } catch (error) {
    ElMessage.error('加载实验室数据失败')
  } finally {
    labLoading.value = false
  }
}

const openReservationDialog = (lab, slot) => {
  const timeInfo = timeSlotMap[slot.timeSlot]
  if (!timeInfo) return

  reservationForm.labId = lab.id
  reservationForm.labName = lab.labName
  reservationForm.date = selectedDate.value
  reservationForm.timeSlot = slot.timeSlot
  reservationForm.startTime = `${selectedDate.value} ${timeInfo.start}`
  reservationForm.endTime = `${selectedDate.value} ${timeInfo.end}`
  reservationForm.purpose = ''
  dialogVisible.value = true
}

const submitReservation = async () => {
  if (!reservationForm.purpose.trim()) {
    ElMessage.warning('请输入实验用途')
    return
  }

  try {
    const response = await axios.post('/api/reservations', {
      labId: reservationForm.labId,
      reservationDate: reservationForm.date,
      startTime: reservationForm.startTime,
      endTime: reservationForm.endTime,
      purpose: reservationForm.purpose
    }, {
      headers: {
        'Content-Type': 'application/json'
      }
    })

    if (response.data.code === 200) {
      ElMessage.success('预约提交成功')
      dialogVisible.value = false
      loadLabs()
    } else {
      ElMessage.error(response.data.message || '预约失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '预约失败')
  }
}

const getStatusType = (status) => {
  const typeMap = {
    'PENDING': 'warning',
    'APPROVED': 'success',
    'REJECTED': 'danger',
    'CANCELLED': 'info'
  }
  return typeMap[status] || 'info'
}

const getStatusText = (status) => {
  const textMap = {
    'PENDING': '待审批',
    'APPROVED': '已通过',
    'REJECTED': '已拒绝',
    'CANCELLED': '已取消'
  }
  return textMap[status] || status
}

onMounted(() => {
  loadLabs()
})
</script>

<style scoped>
.lab-reservation-container {
  padding: 20px;
}
.mb-20 { margin-bottom: 20px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.empty-text { text-align: center; color: #909399; padding: 40px 0; }

.lab-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}

.lab-card {
  background: #f0f8ff;
  border: 1px solid #d9ecff;
  border-radius: 8px;
  padding: 15px;
}

.lab-card-header {
  margin-bottom: 10px;
  padding-bottom: 10px;
  border-bottom: 1px solid #d9ecff;
}

.lab-id {
  font-weight: bold;
  color: #2563eb;
  margin-bottom: 5px;
}

.lab-name {
  font-size: 14px;
  color: #1e293b;
}

.lab-card-body {
  margin-bottom: 15px;
}

.lab-info-item {
  font-size: 13px;
  color: #64748b;
  margin-bottom: 5px;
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

.time-slots-grid {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.slot-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  background: white;
  border-radius: 4px;
  border: 1px solid #e2e8f0;
}

.slot-time {
  font-size: 13px;
  color: #475569;
  font-weight: 500;
}

.slot-free {
  font-size: 12px;
  color: #22c55e;
}

.slot-booked {
  font-size: 12px;
  color: #ef4444;
}

.slot-pending {
  font-size: 12px;
  color: #f59e0b;
}
</style>
