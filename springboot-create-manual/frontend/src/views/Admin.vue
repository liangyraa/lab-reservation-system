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
          <el-breadcrumb-item>系统首页</el-breadcrumb-item>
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
        <template v-if="activeMenu === 'home'">
          <el-card class="welcome-card">
            <p>您好，{{ userName }}！欢迎使用本系统</p>
          </el-card>

          <el-row :gutter="20">
            <el-col :span="12">
              <el-card class="notice-card">
                <h3>今日预约统计</h3>
                <div class="chart-placeholder" v-loading="statsLoading">
                  <el-statistic title="总预约数" :value="todayStats.total" />
                  <el-statistic title="已通过" :value="todayStats.approved" style="color: #67c23a;" />
                  <el-statistic title="待审批" :value="todayStats.pending" style="color: #e6a23c;" />
                </div>
              </el-card>
            </el-col>
            <el-col :span="12">
              <el-card class="chart-card">
                <h3>实验室概览</h3>
                <div class="chart-placeholder" v-loading="statusLoading">
                  <el-statistic title="总实验室" :value="labStatusList.length" />
                  <el-statistic title="使用中" :value="busyCount" style="color: #f56c6c;" />
                  <el-statistic title="待审批" :value="pendingCount" style="color: #e6a23c;" />
                </div>
              </el-card>
            </el-col>
          </el-row>

          <el-card class="status-card" shadow="hover" v-loading="statusLoading">
            <template #header>
              <div class="card-header">
                <h3>今日各时段使用情况</h3>
                <el-tag type="primary" effect="dark">{{ currentDate }}</el-tag>
              </div>
            </template>
            <el-table :data="labStatusList" stripe style="width: 100%">
              <el-table-column prop="id" label="编号" width="80" align="center" />
              <el-table-column prop="labName" label="实验室名称" width="200" />
              <el-table-column label="各时段状态">
                <template #default="scope">
                  <div v-if="scope.row.timeSlots && scope.row.timeSlots.length > 0" style="display: flex; gap: 8px; flex-wrap: wrap;">
                    <el-tag
                        v-for="(slot, index) in scope.row.timeSlots"
                        :key="index"
                        :type="slot.booked ? 'danger' : (slot.pending ? 'warning' : 'success')"
                        effect="light"
                        size="large"
                    >
                      {{ slot.timeSlot }} {{ slot.booked ? '已预约' : (slot.pending ? '待审批' : '空闲') }}
                    </el-tag>
                  </div>
                  <el-tag v-else type="info" effect="plain">暂无数据</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </template>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown } from '@element-plus/icons-vue'
import axios from 'axios'
import AdminSidebar from '../components/AdminSidebar.vue'

const router = useRouter()
const userName = ref(localStorage.getItem('name') || '管理员')
const activeMenu = ref('home')
const statusLoading = ref(false)
const statsLoading = ref(false)
const labStatusList = ref([])
const todayStats = reactive({
  total: 0,
  approved: 0,
  pending: 0
})

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers['Authorization'] = 'Bearer ' + token
  return config
})

const currentDate = computed(() => new Date().toISOString().split('T')[0])

const busyCount = computed(() => {
  return labStatusList.value.filter(lab =>
    lab.timeSlots && lab.timeSlots.some(slot => slot.booked)
  ).length
})

const pendingCount = computed(() => {
  return labStatusList.value.filter(lab =>
    lab.timeSlots && lab.timeSlots.some(slot => slot.pending)
  ).length
})

const loadLabStatus = async () => {
  statusLoading.value = true
  try {
    const res = await axios.get('/api/labs/reservation-status', {
      params: { date: currentDate.value }
    })
    if (res.data.code === 200) {
      labStatusList.value = res.data.data || []
    }
  } catch (error) {
    console.error('加载状态失败', error)
  } finally {
    statusLoading.value = false
  }
}

const loadTodayStats = async () => {
  statsLoading.value = true
  try {
    const res = await axios.get('/api/reservations', {
      params: { tab: 'all' }
    })
    if (res.data.code === 200) {
      const reservations = res.data.data || []
      const today = currentDate.value
      const todayReservations = reservations.filter(r =>
        r.reservationDate === today || (r.startTime && r.startTime.startsWith(today))
      )
      todayStats.total = todayReservations.length
      todayStats.approved = todayReservations.filter(r => r.status === 'APPROVED').length
      todayStats.pending = todayReservations.filter(r => r.status === 'PENDING').length
    }
  } catch (error) {
    console.error('加载今日统计失败', error)
  } finally {
    statsLoading.value = false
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

onMounted(() => {
  loadLabStatus()
  loadTodayStats()
})
</script>

<style scoped>
.admin-layout {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #f0f2f5;
}

.top-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 60px;
  background: white;
  padding: 0 20px;
  box-shadow: 0 1px 4px rgba(0,0,0,0.08);
  z-index: 100;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 20px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
  color: #0284c7;
}

.logo-icon {
  font-size: 24px;
}

.header-right {
  display: flex;
  align-items: center;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.user-name {
  font-size: 14px;
  color: #1e293b;
}

.main-container {
  display: flex;
  flex: 1;
  overflow: hidden;
}

.sidebar {
  width: 240px;
  background: #0284c7;
  overflow-y: auto;
}

.content {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
}

.welcome-card {
  margin-bottom: 20px;
}

.welcome-card p {
  font-size: 16px;
  color: #1e293b;
  margin: 0;
}

.notice-card {
  margin-bottom: 20px;
  height: 100%;
}

.notice-card h3 {
  margin-bottom: 20px;
  font-size: 16px;
  color: #1e293b;
}

.chart-card {
  margin-bottom: 20px;
  height: 100%;
}

.chart-card h3 {
  margin-bottom: 20px;
  font-size: 16px;
  color: #1e293b;
}

.chart-placeholder {
  display: flex;
  justify-content: space-around;
  align-items: center;
  padding: 20px 0;
}

.status-card {
  border-radius: 12px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-header h3 {
  margin: 0;
  font-size: 16px;
  color: #1e293b;
}
</style>
