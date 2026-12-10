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
          <el-breadcrumb-item>实验室信息管理</el-breadcrumb-item>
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
            <div class="card-header" style="display: flex; align-items: center; gap: 10px;">
              <el-input
                  v-model="searchKeyword"
                  placeholder="搜索实验室名称/位置"
                  style="width: 250px;"
                  clearable
                  @clear="handleSearch"
              >
                <template #prefix>
                  <el-icon><Search /></el-icon>
                </template>
              </el-input>
              <el-button type="primary" @click="handleSearch">搜索</el-button>
              <el-button @click="handleReset">重置</el-button>
              <div style="flex: 1;"></div>
              <el-button type="success" @click="showAddDialog">新增实验室</el-button>
            </div>
          </template>

          <el-table :data="labList" style="width: 100%" v-loading="loading">
            <el-table-column prop="id" label="序号" width="80" />
            <el-table-column prop="labName" label="实验室名称" width="180" />
            <el-table-column prop="location" label="位置" width="180" />
            <el-table-column prop="capacity" label="容量" width="80" />
            <el-table-column prop="equipment" label="设备" />
            <el-table-column prop="openTime" label="开放时间" width="150" />

            <el-table-column prop="status" label="启用状态" width="100">
              <template #default="scope">
                <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
                  {{ scope.row.status === 1 ? '启用' : '禁用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="scope">
                <el-button size="small" @click="showEditDialog(scope.row)">编辑</el-button>
                <el-button size="small" type="danger" @click="handleDelete(scope.row)">删除</el-button>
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
        v-model="timeSlotDialogVisible"
        :title="`实验室时间段状态 - ${currentLab?.labName}`"
        width="600px"
    >
      <el-table :data="timeSlots" style="width: 100%">
        <el-table-column prop="timeSlot" label="时间段" width="150" />
        <el-table-column label="状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.booked ? 'warning' : 'success'">
              {{ scope.row.booked ? '已预约' : '空闲' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="预约信息">
          <template #default="scope">
            <div v-if="scope.row.booked">
              <p><strong>申请人：</strong>{{ scope.row.bookedBy }}</p>
              <p><strong>用途：</strong>{{ scope.row.purpose }}</p>
            </div>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog
        v-model="dialogVisible"
        :title="dialogTitle"
        width="600px"
    >
      <el-form :model="labForm" :rules="labRules" ref="labFormRef" label-width="100px">
        <el-form-item label="实验室名称" prop="labName">
          <el-input v-model="labForm.labName" placeholder="请输入实验室名称" />
        </el-form-item>
        <el-form-item label="位置" prop="location">
          <el-input v-model="labForm.location" placeholder="请输入位置" />
        </el-form-item>
        <el-form-item label="容量" prop="capacity">
          <el-input-number v-model="labForm.capacity" :min="1" :max="200" />
        </el-form-item>
        <el-form-item label="设备" prop="equipment">
          <el-input v-model="labForm.equipment" type="textarea" placeholder="请输入设备信息" :rows="3" />
        </el-form-item>
        <el-form-item label="开放时间" prop="openTime">
          <el-input v-model="labForm.openTime" placeholder="例：08:00-22:00" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="labForm.status">
            <el-radio :label="1">启用</el-radio>
            <el-radio :label="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, Search } from '@element-plus/icons-vue'
import axios from 'axios'
import AdminSidebar from '../components/AdminSidebar.vue'

const router = useRouter()
const userName = ref(localStorage.getItem('name') || '管理员')
const loading = ref(false)
const submitLoading = ref(false)
const dialogVisible = ref(false)
const dialogTitle = ref('新增实验室')
const labFormRef = ref(null)
const searchKeyword = ref('')
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const timeSlotDialogVisible = ref(false)
const currentLab = ref(null)
const timeSlots = ref([])

const labList = ref([])

const labForm = reactive({
  id: null,
  labName: '',
  location: '',
  capacity: 50,
  equipment: '',
  openTime: '08:00-22:00',
  status: 1
})

const labRules = {
  labName: [{ required: true, message: '请输入实验室名称', trigger: 'blur' }],
  location: [{ required: true, message: '请输入位置', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入容量', trigger: 'blur' }]
}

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

const loadLabList = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: currentPage.value,
      pageSize: pageSize.value
    }
    if (searchKeyword.value) params.keyword = searchKeyword.value

    const response = await axios.get('/api/labs/page', { params })
    if (response.data.code === 200) {
      labList.value = response.data.data.records
      total.value = response.data.data.total
    }
  } catch (error) {
    ElMessage.error('加载实验室列表失败')
  } finally {
    loading.value = false
  }
}

const getUsageStatus = (lab) => {
  if (!lab.useStatus || lab.useStatus === '空闲') {
    return { type: 'success', text: '空闲' }
  }
  if (lab.useStatus === '使用中') {
    return { type: 'warning', text: '使用中' }
  }
  if (lab.useStatus === '待审批') {
    return { type: 'info', text: '待审批' }
  }
  return { type: 'success', text: '空闲' }
}

const showTimeSlotDialog = async (lab) => {
  currentLab.value = lab
  timeSlotDialogVisible.value = true

  try {
    const response = await axios.get(`/api/labs/${lab.id}`)
    if (response.data.code === 200) {
      timeSlots.value = response.data.data.timeSlots || []
    }
  } catch (error) {
    ElMessage.error('加载时间段信息失败')
  }
}

const handleSearch = () => {
  currentPage.value = 1
  loadLabList()
}

const handleReset = () => {
  searchKeyword.value = ''
  currentPage.value = 1
  loadLabList()
}

const handlePageChange = (page) => {
  currentPage.value = page
  loadLabList()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  currentPage.value = 1
  loadLabList()
}

const showAddDialog = () => {
  dialogTitle.value = '新增实验室'
  Object.assign(labForm, {
    id: null,
    labName: '',
    location: '',
    capacity: 50,
    equipment: '',
    openTime: '08:00-22:00',
    status: 1
  })
  dialogVisible.value = true
}

const showEditDialog = (row) => {
  dialogTitle.value = '编辑实验室'
  Object.assign(labForm, row)
  dialogVisible.value = true
}

const handleSubmit = async () => {
  try {
    await labFormRef.value.validate()
    submitLoading.value = true

    let response
    if (labForm.id) {
      response = await axios.put('/api/labs', labForm)
    } else {
      response = await axios.post('/api/labs', labForm)
    }

    if (response.data.code === 200) {
      ElMessage.success(labForm.id ? '更新成功' : '新增成功')
      dialogVisible.value = false
      loadLabList()
    } else {
      ElMessage.error(response.data.message)
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('操作失败')
    }
  } finally {
    submitLoading.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该实验室吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const response = await axios.delete(`/api/labs/${row.id}`)
    if (response.data.code === 200) {
      ElMessage.success('删除成功')
      loadLabList()
    } else {
      ElMessage.error('删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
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
  loadLabList()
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
.pagination { margin-top: 20px; text-align: right; }
</style>
