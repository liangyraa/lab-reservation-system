<template>
  <div class="admin-layout">
    <header class="top-header">
      <div class="header-left">
        <div class="logo">
          <span class="logo-icon">🔬</span>
          <span>实验室预约系统</span>
        </div>
        <el-breadcrumb separator="/">
          <el-breadcrumb-item :to="{ path: '/student' }">首页</el-breadcrumb-item>
          <el-breadcrumb-item>学生工作台</el-breadcrumb-item>
        </el-breadcrumb>
      </div>
      <div class="header-right">
        <div class="user-info">
          <el-avatar :size="36" style="background: #2563eb;">{{ userName.charAt(0) }}</el-avatar>
          <span class="user-name">{{ userName }}</span>
          <el-dropdown @command="handleCommand">
            <span class="el-dropdown-link"><el-icon><ArrowDown /></el-icon></span>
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
      <aside class="sidebar">
        <el-menu
            :default-active="activeMenu"
            background-color="#0284c7"
            text-color="#e0f2fe"
            active-text-color="#ffffff"
            @select="handleMenuSelect"
        >
          <el-menu-item index="home">
            <el-icon><HomeFilled /></el-icon>
            <span>系统首页</span>
          </el-menu-item>

          <el-sub-menu index="personal">
            <template #title>
              <el-icon><User /></el-icon>
              <span>个人信息管理</span>
            </template>
            <el-menu-item index="view-profile">个人信息查看</el-menu-item>
            <el-menu-item index="edit-profile">修改个人信息</el-menu-item>
          </el-sub-menu>

          <el-sub-menu index="reservation">
            <template #title>
              <el-icon><Calendar /></el-icon>
              <span>实验室查询预约</span>
            </template>
            <el-menu-item index="lab-reservation">实验室预约</el-menu-item>
            <el-menu-item index="approval-view">审批信息查看</el-menu-item>
          </el-sub-menu>

          <el-sub-menu index="report">
            <template #title>
              <el-icon><Document /></el-icon>
              <span>实验报告上传</span>
            </template>
            <el-menu-item index="upload-report">上传报告</el-menu-item>
            <el-menu-item index="review-result">查看批改结果</el-menu-item>
          </el-sub-menu>
        </el-menu>
      </aside>

      <main class="content">
        <template v-if="activeMenu === 'home'">
          <el-card class="welcome-card">
            <p>您好，{{ userName }}同学！欢迎使用本系统</p>
          </el-card>
          <el-row :gutter="20" v-loading="statsLoading">
            <el-col :span="8">
              <el-card><el-statistic title="我的预约" :value="totalReservations" /></el-card>
            </el-col>
            <el-col :span="8">
              <el-card><el-statistic title="已通过" :value="approvedCount" /></el-card>
            </el-col>
            <el-col :span="8">
              <el-card><el-statistic title="待审批" :value="pendingCount" /></el-card>
            </el-col>
          </el-row>
        </template>

        <!-- 个人信息查看 -->
        <el-card v-if="activeMenu === 'view-profile'">
          <template #header><span>个人信息查看</span></template>
          <el-descriptions :column="2" border v-loading="loading">
            <el-descriptions-item label="学号">{{ studentInfo.username || '-' }}</el-descriptions-item>
            <el-descriptions-item label="姓名">{{ studentInfo.name || '-' }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ studentInfo.phone || '-' }}</el-descriptions-item>
            <el-descriptions-item label="邮箱">{{ studentInfo.email || '-' }}</el-descriptions-item>
            <el-descriptions-item label="班级">{{ studentInfo.className || '-' }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="studentInfo.status === 1 ? 'success' : 'danger'">
                {{ studentInfo.status === 1 ? '正常' : '禁用' }}
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 修改个人信息 -->
        <el-card v-if="activeMenu === 'edit-profile'">
          <template #header><span>修改个人信息</span></template>
          <el-form :model="editForm" :rules="editRules" ref="editFormRef" label-width="100px" v-loading="submitLoading" style="max-width: 500px;">
            <el-form-item label="学号">
              <el-input v-model="editForm.username" disabled />
            </el-form-item>
            <el-form-item label="姓名" prop="name">
              <el-input v-model="editForm.name" placeholder="请输入姓名" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="editForm.phone" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="editForm.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item label="班级" prop="className">
              <el-input v-model="editForm.className" placeholder="请输入班级" />
            </el-form-item>

            <el-divider>修改密码（选填）</el-divider>
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="editForm.oldPassword" type="password" placeholder="请输入原密码" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="editForm.newPassword" type="password" placeholder="请输入新密码" show-password />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input v-model="editForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" @click="handleUpdate">保存修改</el-button>
              <el-button @click="loadStudentInfo">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <!-- 实验室预约 -->
        <LabReservation v-if="activeMenu === 'lab-reservation'" />

        <!-- 审批信息查看 -->
        <ApprovalView v-if="activeMenu === 'approval-view'" />

        <!-- 上传报告 -->
        <UploadReport v-if="activeMenu === 'upload-report'" />

        <!-- 查看批改结果 -->
        <StudentReviewResult v-if="activeMenu === 'review-result'" />

      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, HomeFilled, User, Calendar, Document } from '@element-plus/icons-vue'
import axios from 'axios'
import LabReservation from './LabReservation.vue'
import ApprovalView from './ApprovalView.vue'
import UploadReport from './UploadReport.vue'
import StudentReviewResult from './StudentReviewResult.vue'

const router = useRouter()
const userName = ref(localStorage.getItem('name') || '学生')
const activeMenu = ref('home')
const loading = ref(false)
const submitLoading = ref(false)
const statsLoading = ref(false)
const editFormRef = ref(null)
const totalReservations = ref(0)
const approvedCount = ref(0)
const pendingCount = ref(0)

const studentInfo = reactive({
  username: '',
  name: '',
  phone: '',
  email: '',
  className: '',
  status: 1
})

const editForm = reactive({
  username: '',
  name: '',
  phone: '',
  email: '',
  className: '',
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validatePass2 = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入密码'))
  } else if (value !== editForm.newPassword) {
    callback(new Error('两次输入密码不一致'))
  } else {
    callback()
  }
}

const editRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '请输入正确的邮箱', trigger: 'blur' }],
  className: [{ required: true, message: '请输入班级', trigger: 'blur' }],
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度6-20位', trigger: 'blur' }
  ],
  confirmPassword: [{ validator: validatePass2, trigger: 'blur' }]
}

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

const loadReservationStats = async () => {
  statsLoading.value = true
  try {
    const response = await axios.get('/api/reservations/my')
    if (response.data.code === 200) {
      const reservations = response.data.data || []
      totalReservations.value = reservations.length
      approvedCount.value = reservations.filter(r => r.status === 'APPROVED').length
      pendingCount.value = reservations.filter(r => r.status === 'PENDING').length
    }
  } catch (error) {
    console.error('加载统计数据失败', error)
  } finally {
    statsLoading.value = false
  }
}

const loadStudentInfo = async () => {
  loading.value = true
  try {
    const response = await axios.get('/api/students/me')
    if (response.data.code === 200) {
      const data = response.data.data
      Object.assign(studentInfo, data)
      Object.assign(editForm, {
        username: data.username,
        name: data.name,
        phone: data.phone,
        email: data.email,
        className: data.className,
        oldPassword: '',
        newPassword: '',
        confirmPassword: ''
      })
    }
  } catch (error) {
    ElMessage.error('加载个人信息失败')
  } finally {
    loading.value = false
  }
}

const handleUpdate = async () => {
  if (!editFormRef.value) return
  await editFormRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        const response = await axios.put('/api/students/me', editForm)
        if (response.data.code === 200) {
          ElMessage.success('修改成功')
          userName.value = editForm.name
          localStorage.setItem('name', editForm.name)
          loadStudentInfo()
        } else {
          ElMessage.error(response.data.message || '修改失败')
        }
      } catch (error) {
        ElMessage.error(error.response?.data?.message || '修改失败')
      } finally {
        submitLoading.value = false
      }
    }
  })
}

const handleMenuSelect = (index) => {
  activeMenu.value = index
  if (index === 'home') {
    loadReservationStats()
  }
  if (index === 'view-profile' || index === 'edit-profile') {
    loadStudentInfo()
  }
}

const handleCommand = (command) => {
  if (command === 'logout') {
    localStorage.clear()
    ElMessage.success('退出成功')
    router.push('/')
  } else if (command === 'profile') {
    activeMenu.value = 'view-profile'
    loadStudentInfo()
  }
}

onMounted(() => {
  loadReservationStats()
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
.welcome-card { margin-bottom: 20px; }
.welcome-card p { font-size: 16px; color: #1e293b; }
</style>
