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
          <el-breadcrumb-item>数据可视化</el-breadcrumb-item>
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
              <h3>实验室使用统计</h3>
              <div class="date-picker-wrapper">
                <el-date-picker
                    v-model="selectedDate"
                    type="date"
                    placeholder="选择日期"
                    value-format="YYYY-MM-DD"
                    @change="loadStatistics"
                />
              </div>
            </div>
          </template>

          <div class="date-info">
            <el-tag :type="dateInfo.type" effect="dark" size="large">
              {{ dateInfo.text }}
            </el-tag>
          </div>

          <div class="stats-cards">
            <el-card class="stat-card" shadow="hover">
              <div class="stat-content">
                <div class="stat-icon" style="background: #e3f2fd;">
                  <el-icon size="32" color="#2196f3"><Calendar /></el-icon>
                </div>
                <div class="stat-info">
                  <div class="stat-value">{{ totalReservations }}</div>
                  <div class="stat-label">总预约数</div>
                </div>
              </div>
            </el-card>

            <el-card class="stat-card" shadow="hover">
              <div class="stat-content">
                <div class="stat-icon" style="background: #e8f5e9;">
                  <el-icon size="32" color="#4caf50"><CircleCheck /></el-icon>
                </div>
                <div class="stat-info">
                  <div class="stat-value">{{ usageRate }}%</div>
                  <div class="stat-label">今日使用率</div>
                </div>
              </div>
            </el-card>

            <el-card class="stat-card" shadow="hover">
              <div class="stat-content">
                <div class="stat-icon" style="background: #fff3e0;">
                  <el-icon size="32" color="#ff9800"><Clock /></el-icon>
                </div>
                <div class="stat-info">
                  <div class="stat-value">{{ pendingCount }}</div>
                  <div class="stat-label">待审批数</div>
                </div>
              </div>
            </el-card>
          </div>

          <div class="charts-row">
            <el-card class="chart-card" shadow="hover">
              <template #header>
                <div class="chart-title">各实验室预约次数</div>
              </template>
              <div ref="barChartRef" class="chart-container"></div>
            </el-card>

            <el-card class="chart-card" shadow="hover">
              <template #header>
                <div class="chart-title">预约状态分布</div>
              </template>
              <div ref="pieChartRef" class="chart-container"></div>
            </el-card>
          </div>

          <el-card class="chart-card full-width" shadow="hover">
            <template #header>
              <div class="chart-title">近7天使用趋势</div>
            </template>
            <div ref="lineChartRef" class="chart-container-large"></div>
          </el-card>

        </el-card>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, Calendar, CircleCheck, Clock } from '@element-plus/icons-vue'
import axios from 'axios'
import * as echarts from 'echarts'
import AdminSidebar from '../components/AdminSidebar.vue'

const router = useRouter()
const userName = ref(localStorage.getItem('name') || '管理员')
const selectedDate = ref(new Date().toISOString().split('T')[0])
const labList = ref([])
const barChartRef = ref(null)
const pieChartRef = ref(null)
const lineChartRef = ref(null)

let barChart = null
let pieChart = null
let lineChart = null

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

const dateInfo = computed(() => {
  const today = new Date().toISOString().split('T')[0]
  if (selectedDate.value === today) {
    return { text: '今日', type: 'primary' }
  } else if (selectedDate.value < today) {
    return { text: '历史记录', type: 'info' }
  } else {
    return { text: '未来预约', type: 'warning' }
  }
})

const totalReservations = computed(() => {
  let count = 0
  labList.value.forEach(lab => {
    if (lab.timeSlots) {
      lab.timeSlots.forEach(slot => {
        if (slot.booked || slot.pending) count++
      })
    }
  })
  return count
})

const pendingCount = computed(() => {
  let count = 0
  labList.value.forEach(lab => {
    if (lab.timeSlots) {
      lab.timeSlots.forEach(slot => {
        if (slot.pending) count++
      })
    }
  })
  return count
})

const usageRate = computed(() => {
  let total = 0
  let booked = 0
  labList.value.forEach(lab => {
    if (lab.timeSlots) {
      total += lab.timeSlots.length
      lab.timeSlots.forEach(slot => {
        if (slot.booked) booked++
      })
    }
  })
  return total > 0 ? Math.round((booked / total) * 100) : 0
})

const initBarChart = () => {
  if (!barChartRef.value) return
  if (barChart) barChart.dispose()
  barChart = echarts.init(barChartRef.value)

  const labNames = labList.value.map(lab => lab.labName)
  const bookedCounts = labList.value.map(lab => {
    if (!lab.timeSlots) return 0
    return lab.timeSlots.filter(slot => slot.booked).length
  })

  const option = {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: labNames, axisLabel: { interval: 0, rotate: 30 } },
    yAxis: { type: 'value', name: '预约次数' },
    series: [{ name: '已预约', type: 'bar', data: bookedCounts, itemStyle: { color: '#2196f3' }, barWidth: '60%' }]
  }
  barChart.setOption(option)
}

const initPieChart = () => {
  if (!pieChartRef.value) return
  if (pieChart) pieChart.dispose()
  pieChart = echarts.init(pieChartRef.value)

  let booked = 0, pending = 0, free = 0
  labList.value.forEach(lab => {
    if (lab.timeSlots) {
      lab.timeSlots.forEach(slot => {
        if (slot.booked) booked++
        else if (slot.pending) pending++
        else free++
      })
    }
  })

  const option = {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { orient: 'vertical', left: 'left' },
    series: [{
      name: '预约状态', type: 'pie', radius: '60%',
      data: [
        { value: booked, name: '已预约', itemStyle: { color: '#f44336' } },
        { value: pending, name: '待审批', itemStyle: { color: '#ff9800' } },
        { value: free, name: '空闲', itemStyle: { color: '#4caf50' } }
      ],
      emphasis: { itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0, 0, 0, 0.5)' } }
    }]
  }
  pieChart.setOption(option)
}

const initLineChart = async () => {
  if (!lineChartRef.value) return
  if (lineChart) lineChart.dispose()
  lineChart = echarts.init(lineChartRef.value)

  try {
    const response = await axios.get('/api/labs/trend/last-7-days')
    if (response.data.code === 200) {
      const trendData = response.data.data || []
      const option = {
        tooltip: { trigger: 'axis' },
        xAxis: { type: 'category', data: trendData.map(item => item.date) },
        yAxis: { type: 'value', name: '预约数' },
        series: [{
          name: '预约数', type: 'line', data: trendData.map(item => item.count),
          smooth: true, itemStyle: { color: '#4caf50' }, areaStyle: { color: 'rgba(76, 175, 80, 0.2)' }
        }]
      }
      lineChart.setOption(option)
    }
  } catch (error) {
    console.error('加载趋势数据失败', error)
  }
}

const loadStatistics = async () => {
  try {
    const response = await axios.get('/api/labs/reservation-status', { params: { date: selectedDate.value } })
    if (response.data.code === 200) {
      labList.value = response.data.data || []
      await nextTick()
      initBarChart()
      initPieChart()
      await initLineChart()
    }
  } catch (error) {
    ElMessage.error('加载统计数据失败')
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

const handleResize = () => {
  barChart?.resize()
  pieChart?.resize()
  lineChart?.resize()
}

onMounted(async () => {
  await loadStatistics()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  barChart?.dispose()
  pieChart?.dispose()
  lineChart?.dispose()
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.date-info { margin-bottom: 20px; }
.stats-cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px; margin-bottom: 20px; }
.stat-card { text-align: center; }
.stat-content { display: flex; align-items: center; gap: 15px; padding: 10px; }
.stat-icon { width: 60px; height: 60px; border-radius: 50%; display: flex; align-items: center; justify-content: center; }
.stat-value { font-size: 28px; font-weight: 600; color: #1e293b; }
.stat-label { font-size: 14px; color: #64748b; margin-top: 5px; }
.charts-row { display: grid; grid-template-columns: repeat(2, 1fr); gap: 20px; margin-bottom: 20px; }
.chart-card { margin-bottom: 20px; overflow: hidden; }
.chart-title { font-size: 16px; font-weight: 600; color: #1e293b; }
.chart-container { height: 350px; }
.chart-container-large { height: 400px; }
.full-width { grid-column: span 2; }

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
</style>
