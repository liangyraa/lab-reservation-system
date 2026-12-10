<template>
  <div class="approval-view-container">
    <el-card>
      <template #header><span>我的预约记录</span></template>
      <el-table :data="myReservations" v-loading="reservationLoading" border>
        <el-table-column label="实验室" prop="labName" />
        <el-table-column label="日期" prop="reservationDate" />
        <el-table-column label="时间段" prop="timeSlot" />
        <el-table-column label="实验用途" prop="purpose" />
        <el-table-column label="状态">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" type="danger" size="small" @click="handleCancel(row.id)">
              取消预约
            </el-button>
            <el-button v-if="row.status === 'APPROVED'" type="primary" size="small" @click="handleExportApproval(row.id)">
              导出审批单
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'

const myReservations = ref([])
const reservationLoading = ref(false)

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

const loadMyReservations = async () => {
  reservationLoading.value = true
  try {
    const response = await axios.get('/api/reservations/my')
    if (response.data.code === 200) {
      const reservations = response.data.data || []
      myReservations.value = reservations.map(item => {
        const date = item.reservationDate ? item.reservationDate : (item.startTime ? item.startTime.split(' ')[0] : '')
        const startTime = item.startTime ? item.startTime.split(' ')[1].substring(0, 5) : ''
        const endTime = item.endTime ? item.endTime.split(' ')[1].substring(0, 5) : ''
        return {
          ...item,
          reservationDate: date,
          timeSlot: `${startTime}-${endTime}`
        }
      })
    }
  } catch (error) {
    ElMessage.error('加载预约记录失败')
  } finally {
    reservationLoading.value = false
  }
}

const handleCancel = async (id) => {
  try {
    await ElMessageBox.confirm('确定要取消该预约吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const response = await axios.post(`/api/reservations/cancel/${id}`)
    if (response.data.code === 200) {
      ElMessage.success('取消成功')
      loadMyReservations()
    } else {
      ElMessage.error(response.data.message || '取消失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.response?.data?.message || '取消失败')
    }
  }
}

const handleExportApproval = (id) => {
  const token = localStorage.getItem('token')
  const url = `/api/reservations/export-approval/${id}`

  const link = document.createElement('a')
  link.href = url
  link.download = `approval_form_${id}.pdf`
  link.style.display = 'none'

  const xhr = new XMLHttpRequest()
  xhr.open('GET', url, true)
  xhr.setRequestHeader('Authorization', 'Bearer ' + token)
  xhr.responseType = 'blob'

  xhr.onload = function() {
    if (xhr.status === 200) {
      const blob = xhr.response
      const downloadUrl = window.URL.createObjectURL(blob)
      link.href = downloadUrl
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(downloadUrl)
      ElMessage.success('审批单导出成功')
    } else {
      ElMessage.error('导出失败，请重试')
    }
  }

  xhr.onerror = function() {
    ElMessage.error('导出失败，请检查网络连接')
  }

  xhr.send()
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
  loadMyReservations()
})
</script>

<style scoped>
.approval-view-container {
  padding: 0;
}
</style>
