<template>
  <div class="admin-layout">
    <header class="top-header">
      <div class="header-left">
        <div class="logo">
          <span class="logo-icon">🔬</span>
          <span>实验室预约系统</span>
        </div>
        <el-breadcrumb separator="/">
          <el-breadcrumb-item :to="{ path: '/admin' }">首页</el-breadcrumb-item>
          <el-breadcrumb-item>预约数据导出</el-breadcrumb-item>
        </el-breadcrumb>
      </div>
      <div class="header-right">
        <div class="user-info">
          <el-avatar :size="36" style="background: #2563eb;">{{ userName.charAt(0) }}</el-avatar>
          <span class="user-name">{{ userName }}</span>
          <el-dropdown @command="handleCommand">
            <span class="el-dropdown-link">
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人信息</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <div class="main-container">
      <AdminSidebar />

      <main class="content">
        <el-card>
          <template #header>
            <h3><el-icon><Download /></el-icon> 预约数据导出</h3>
          </template>

          <el-form :model="exportForm" label-width="100px" class="export-form">
            <el-row :gutter="20">
              <el-col :span="8">
                <el-form-item label="开始日期">
                  <el-date-picker
                    v-model="exportForm.startDate"
                    type="date"
                    placeholder="选择开始日期"
                    value-format="YYYY-MM-DD"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="结束日期">
                  <el-date-picker
                    v-model="exportForm.endDate"
                    type="date"
                    placeholder="选择结束日期"
                    value-format="YYYY-MM-DD"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="预约人">
                  <el-input
                    v-model="exportForm.userName"
                    placeholder="输入预约人姓名筛选"
                    clearable
                  />
                </el-form-item>
              </el-col>
            </el-row>

            <el-form-item>
              <el-button type="primary" @click="handlePreview" :icon="Search" :loading="previewLoading">
                预览数据
              </el-button>
              <el-button type="success" @click="handleExport" :icon="Download" :loading="exporting" :disabled="previewData.length === 0">
                导出Excel表格
              </el-button>
              <el-button @click="resetExportForm">重置条件</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <el-card v-if="previewData.length > 0" style="margin-top: 20px;">
          <template #header>
            <div class="preview-header">
              <h3>筛选结果预览</h3>
              <el-tag type="success">共 {{ previewData.length }} 条记录</el-tag>
            </div>
          </template>

          <el-table :data="previewData" stripe style="width: 100%" v-loading="previewLoading">
            <el-table-column type="index" label="序号" width="80" />
            <el-table-column prop="labName" label="实验室" width="180" />
            <el-table-column prop="userName" label="预约人" width="120" />
            <el-table-column label="预约日期" width="120">
              <template #default="{ row }">
                {{ row.reservationDate }}
              </template>
            </el-table-column>
            <el-table-column label="时间段" width="220">
              <template #default="{ row }">
                {{ formatTimeRange(row.startTime, row.endTime) }}
              </template>
            </el-table-column>
            <el-table-column prop="purpose" label="预约用途" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="getStatusType(row.status)">
                  {{ getStatusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" width="180">
              <template #default="{ row }">
                {{ formatDateTime(row.createTime) }}
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, Download, Search } from '@element-plus/icons-vue'
import axios from 'axios'
import AdminSidebar from '../components/AdminSidebar.vue'

const router = useRouter()
const userName = ref(localStorage.getItem('name') || '管理员')
const exporting = ref(false)
const previewLoading = ref(false)
const previewData = ref([])

const exportForm = reactive({
  startDate: '',
  endDate: '',
  userName: ''
})

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers['Authorization'] = 'Bearer ' + token
  return config
})

const handlePreview = async () => {
  try {
    previewLoading.value = true
    const params = new URLSearchParams()
    if (exportForm.startDate) params.append('startDate', exportForm.startDate)
    if (exportForm.endDate) params.append('endDate', exportForm.endDate)
    if (exportForm.userName) params.append('userName', exportForm.userName)

    const response = await axios.get(`/api/reservations/preview?${params.toString()}`)

    if (response.data.code === 200) {
      previewData.value = response.data.data || []
      if (previewData.value.length === 0) {
        ElMessage.warning('未找到符合条件的记录')
      } else {
        ElMessage.success(`已找到 ${previewData.value.length} 条记录`)
      }
    }
  } catch (error) {
    ElMessage.error('加载预览数据失败')
  } finally {
    previewLoading.value = false
  }
}

const handleExport = async () => {
  if (previewData.value.length === 0) {
    ElMessage.warning('请先预览数据')
    return
  }

  try {
    exporting.value = true
    const params = new URLSearchParams()
    if (exportForm.startDate) params.append('startDate', exportForm.startDate)
    if (exportForm.endDate) params.append('endDate', exportForm.endDate)
    if (exportForm.userName) params.append('userName', exportForm.userName)

    const response = await axios.get(`/api/reservations/export?${params.toString()}`, {
      responseType: 'blob'
    })

    const blob = new Blob([response.data], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    })

    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `预约记录_${new Date().getTime()}.xlsx`
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    ElMessage.success('导出成功')
  } catch (error) {
    ElMessage.error('导出失败')
  } finally {
    exporting.value = false
  }
}

const resetExportForm = () => {
  exportForm.startDate = ''
  exportForm.endDate = ''
  exportForm.userName = ''
  previewData.value = []
}

const formatTimeRange = (startTime, endTime) => {
  if (!startTime || !endTime) return '-'
  const startTimeStr = startTime.includes(' ') ? startTime.split(' ')[1] : startTime
  const endTimeStr = endTime.includes(' ') ? endTime.split(' ')[1] : endTime
  return `${startTimeStr} - ${endTimeStr}`
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  return new Date(dateTime).toLocaleString('zh-CN')
}

const getStatusType = (status) => {
  const map = {
    'PENDING': 'warning',
    'APPROVED': 'success',
    'REJECTED': 'danger',
    'CANCELLED': 'info'
  }
  return map[status] || 'info'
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

const handleCommand = (command) => {
  if (command === 'logout') {
    localStorage.clear()
    ElMessage.success('退出成功')
    router.push('/')
  } else if (command === 'profile') {
    router.push('/admin/profile/view')
  }
}

</script>

<style scoped>
.admin-layout { display: flex; flex-direction: column; height: 100vh; background: #f0f2f5; }
.top-header { display: flex; justify-content: space-between; align-items: center; height: 60px; background: white; padding: 0 20px; box-shadow: 0 1px 4px rgba(0,0,0,0.08); z-index: 100; }
.header-left { display: flex; align-items: center; gap: 20px; }
.logo { display: flex; align-items: center; gap: 8px; font-size: 18px; font-weight: 600; color: #0284c7; }
.logo-icon { font-size: 24px; }
.header-right { display: flex; align-items: center; }
.user-info { display: flex; align-items: center; gap: 10px; cursor: pointer; }
.user-name { font-size: 14px; color: #1e293b; }
.main-container { display: flex; flex: 1; overflow: hidden; }
.sidebar { width: 240px; background: #0284c7; overflow-y: auto; }
.content { flex: 1; padding: 20px; overflow-y: auto; }
.export-form { margin-top: 20px; }
.preview-header { display: flex; justify-content: space-between; align-items: center; }
.preview-header h3 { margin: 0; }
</style>
