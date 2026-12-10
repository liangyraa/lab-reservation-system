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
          <el-breadcrumb-item>预约申请审批</el-breadcrumb-item>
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
            <div class="card-header">
              <el-tabs v-model="activeTab" @tab-change="handleTabChange">
                <el-tab-pane label="待审批" name="pending"></el-tab-pane>
                <el-tab-pane label="已通过" name="approved"></el-tab-pane>
                <el-tab-pane label="已拒绝" name="rejected"></el-tab-pane>
                <el-tab-pane label="全部" name="all"></el-tab-pane>
              </el-tabs>
              <el-button @click="loadReservations" :icon="Refresh">刷新</el-button>
            </div>
          </template>

          <el-table :data="reservationList" style="width: 100%" v-loading="loading">
            <el-table-column prop="id" label="预约ID" width="80" />
            <el-table-column prop="userName" label="申请人" width="120" />
            <el-table-column prop="labName" label="实验室" width="180" />
            <el-table-column label="预约时间" width="280">
              <template #default="scope">
                <div v-if="scope.row.startTime && scope.row.endTime">
                  {{ formatDate(scope.row.startTime) }} {{ formatTime(scope.row.startTime) }} - {{ formatTime(scope.row.endTime) }}
                </div>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column prop="purpose" label="预约用途" />
            <el-table-column label="状态" width="100">
              <template #default="scope">
                <el-tag :type="getStatusType(scope.row.status)">
                  {{ getStatusText(scope.row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="rejectReason" label="拒绝原因" width="200" show-overflow-tooltip />
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="scope">
                <el-button size="small" @click="showDetailDialog(scope.row)">详情</el-button>
                <template v-if="scope.row.status === 'PENDING'">
                  <el-button size="small" type="success" @click="handleApprove(scope.row)">通过</el-button>
                  <el-button size="small" type="danger" @click="showRejectDialog(scope.row)">拒绝</el-button>
                </template>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination" style="margin-top: 20px; text-align: right;">
            <el-pagination
                v-model:current-page="currentPage"
                v-model:page-size="pageSize"
                :page-sizes="[10, 20, 50]"
                layout="total, sizes, prev, pager, next, jumper"
                :total="total"
                @size-change="handleSizeChange"
                @current-change="handlePageChange"
            />
          </div>
        </el-card>
      </main>
    </div>

    <el-dialog
        v-model="detailDialogVisible"
        title="预约详情"
        width="600px"
    >
      <el-descriptions :column="1" border v-if="currentReservation">
        <el-descriptions-item label="预约ID">{{ currentReservation.id }}</el-descriptions-item>
        <el-descriptions-item label="申请人">{{ currentReservation.userName }}</el-descriptions-item>
        <el-descriptions-item label="实验室">{{ currentReservation.labName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="预约时间">
          <div v-if="currentReservation.startTime && currentReservation.endTime">
            {{ formatDateTime(currentReservation.startTime) }}<br/>
            {{ formatTime(currentReservation.startTime) }} - {{ formatTime(currentReservation.endTime) }}
          </div>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="预约用途">{{ currentReservation.purpose }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusType(currentReservation.status)">
            {{ getStatusText(currentReservation.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="拒绝原因" v-if="currentReservation.rejectReason">
          {{ currentReservation.rejectReason }}
        </el-descriptions-item>
        <el-descriptions-item label="申请时间">
          {{ currentReservation.createTime ? formatDateTime(currentReservation.createTime) : '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="审批时间" v-if="currentReservation.approvalTime">
          {{ formatDateTime(currentReservation.approvalTime) }}
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog
        v-model="rejectDialogVisible"
        title="拒绝预约"
        width="500px"
    >
      <el-form label-width="100px">
        <el-form-item label="预约ID">
          <span>{{ currentReservation?.id }}</span>
        </el-form-item>
        <el-form-item label="拒绝原因" required>
          <el-input
              v-model="rejectReason"
              type="textarea"
              :rows="4"
              placeholder="请输入拒绝原因"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleReject" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, Refresh } from '@element-plus/icons-vue'
import axios from 'axios'
import AdminSidebar from '../components/AdminSidebar.vue'

const router = useRouter()
const userName = ref(localStorage.getItem('name') || '管理员')
const loading = ref(false)
const submitLoading = ref(false)
const activeTab = ref('pending')
const detailDialogVisible = ref(false)
const rejectDialogVisible = ref(false)
const currentReservation = ref(null)
const rejectReason = ref('')
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const reservationList = ref([])

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

axios.interceptors.response.use(
    response => response,
    error => {
      if (error.response && error.response.status === 401) {
        ElMessage.error('登录已过期，请重新登录')
        localStorage.clear()
        router.push('/')
      }
      return Promise.reject(error)
    }
)

// 核心修复：切换标签时，把tab状态传给后端
const loadReservations = async () => {
  loading.value = true
  try {
    // 给后端传当前标签状态，实现分类过滤
    const response = await axios.get('/api/reservations', {
      params: { tab: activeTab.value }
    })
    if (response.data.code === 200) {
      reservationList.value = response.data.data || []
      total.value = reservationList.value.length
    }
  } catch (error) {
    ElMessage.error('加载预约列表失败')
  } finally {
    loading.value = false
  }
}

const handleTabChange = (tab) => {
  activeTab.value = tab
  currentPage.value = 1 // 切换标签回到第一页
  loadReservations()
}

const handlePageChange = (page) => {
  currentPage.value = page
  loadReservations()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  currentPage.value = 1
  loadReservations()
}

const handleApprove = async (row) => {
  try {
    submitLoading.value = true
    const response = await axios.post('/api/reservations/review', {
      id: row.id,
      status: 1
    }, {
      headers: {
        'Content-Type': 'application/json'
      }
    })

    if (response.data.code === 200) {
      ElMessage.success('审批通过')
      loadReservations()
    } else {
      ElMessage.error(response.data.message)
    }
  } catch (error) {
    ElMessage.error('审批失败：' + (error.response?.data?.message || error.message))
  } finally {
    submitLoading.value = false
  }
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

const showDetailDialog = (row) => {
  currentReservation.value = row
  detailDialogVisible.value = true
}

const showRejectDialog = (row) => {
  currentReservation.value = row
  rejectReason.value = ''
  rejectDialogVisible.value = true
}

const handleReject = async () => {
  if (!rejectReason.value.trim()) {
    ElMessage.warning('请输入拒绝原因')
    return
  }

  try {
    submitLoading.value = true
    const response = await axios.post('/api/reservations/review', {
      id: currentReservation.value.id,
      status: 2,
      rejectReason: rejectReason.value
    }, {
      headers: {
        'Content-Type': 'application/json'
      }
    })

    if (response.data.code === 200) {
      ElMessage.success('已拒绝')
      rejectDialogVisible.value = false
      loadReservations()
    } else {
      ElMessage.error(response.data.message)
    }
  } catch (error) {
    ElMessage.error('操作失败：' + (error.response?.data?.message || error.message))
  } finally {
    submitLoading.value = false
  }
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleDateString('zh-CN')
}

const formatTime = (dateStr) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

const formatDateTime = (dateStr) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleString('zh-CN')
}

const getStatusType = (status) => {
  const map = {
    'PENDING': 'warning',
    'APPROVED': 'success',
    'REJECTED': 'danger'
  }
  return map[status] || 'info'
}

const getStatusText = (status) => {
  const map = {
    'PENDING': '待审批',
    'APPROVED': '已通过',
    'REJECTED': '已拒绝'
  }
  return map[status] || status
}

onMounted(() => {
  loadReservations()
})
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
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>