<!-- frontend/src/views/User.vue -->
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
          <el-breadcrumb-item>用户信息管理</el-breadcrumb-item>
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

        <el-card style="margin-bottom: 20px;">
          <template #header>
            <div class="card-header">
              <el-tabs v-model="activeTab" @tab-change="handleTabChange">
                <el-tab-pane label="学生管理" name="STUDENT">
                  <el-input
                      v-model="searchKeyword"
                      placeholder="搜索姓名/用户名/手机号"
                      style="width: 250px; margin-right: 10px;"
                      clearable
                      @clear="handleSearch"
                  >
                    <template #prefix>
                      <el-icon><Search /></el-icon>
                    </template>
                  </el-input>
                  <el-input
                      v-model="searchClassName"
                      placeholder="搜索班级"
                      style="width: 200px; margin-right: 10px;"
                      clearable
                      @clear="handleSearch"
                  >
                    <template #prefix>
                      <el-icon><School /></el-icon>
                    </template>
                  </el-input>
                  <el-button type="primary" @click="handleSearch">搜索</el-button>
                  <el-button @click="handleReset">重置</el-button>
                  <el-button type="success" @click="showImportDialog">批量导入学生</el-button>
                </el-tab-pane>
                <el-tab-pane label="教师管理" name="TEACHER">
                  <el-input
                      v-model="searchKeyword"
                      placeholder="搜索姓名/用户名/手机号"
                      style="width: 250px; margin-right: 10px;"
                      clearable
                      @clear="handleSearch"
                  >
                    <template #prefix>
                      <el-icon><Search /></el-icon>
                    </template>
                  </el-input>
                  <el-button type="primary" @click="handleSearch">搜索</el-button>
                  <el-button @click="handleReset">重置</el-button>
                  <el-button type="success" @click="showImportDialog">批量导入教师</el-button>
                </el-tab-pane>
                <el-tab-pane label="管理员管理" name="ADMIN">
                  <el-input
                      v-model="searchKeyword"
                      placeholder="搜索姓名/用户名/手机号"
                      style="width: 250px; margin-right: 10px;"
                      clearable
                      @clear="handleSearch"
                  >
                    <template #prefix>
                      <el-icon><Search /></el-icon>
                    </template>
                  </el-input>
                  <el-button type="primary" @click="handleSearch">搜索</el-button>
                  <el-button @click="handleReset">重置</el-button>
                </el-tab-pane>
                <el-tab-pane label="班级管理" name="CLASS">
                  <el-input
                      v-model="searchKeyword"
                      placeholder="搜索班级名称"
                      style="width: 250px; margin-right: 10px;"
                      clearable
                      @clear="handleSearch"
                  >
                    <template #prefix>
                      <el-icon><Search /></el-icon>
                    </template>
                  </el-input>
                  <el-button type="primary" @click="handleSearch">搜索</el-button>
                  <el-button @click="handleReset">重置</el-button>
                  <el-button type="success" @click="showImportDialog">批量导入班级</el-button>
                </el-tab-pane>
              </el-tabs>
              <div style="display: flex; gap: 10px;">
                <el-button type="primary" @click="showAddDialog">新增用户</el-button>
                <el-button type="success" @click="showAddClassDialog">新增班级</el-button>
              </div>
            </div>
          </template>

          <el-table :data="userList" style="width: 100%" v-loading="loading" v-if="activeTab !== 'CLASS'">
            <el-table-column prop="id" label="ID" width="80" />
            <el-table-column prop="username" label="用户名" width="120" />
            <el-table-column prop="name" label="姓名" width="100" />
            <el-table-column label="角色" width="100">
              <template #default="scope">
                <el-tag :type="scope.row.role === 'ADMIN' ? 'danger' : scope.row.role === 'TEACHER' ? 'warning' : 'success'">
                  {{ scope.row.role === 'ADMIN' ? '管理员' : scope.row.role === 'TEACHER' ? '教师' : '学生' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="className" label="班级" width="150" v-if="activeTab === 'STUDENT'" />
            <el-table-column prop="phone" label="手机号" width="130" />
            <el-table-column prop="email" label="邮箱" />
            <el-table-column label="讲授科目" width="150" v-if="activeTab === 'TEACHER'">
              <template #default="scope">
                <div v-if="teacherRelations[scope.row.id]">
                  <el-tag v-for="(item, idx) in getUniqueCourses(scope.row.id)" :key="idx" size="small" style="margin: 2px;">
                    {{ item }}
                  </el-tag>
                </div>
                <span v-else style="color: #999;">-</span>
              </template>
            </el-table-column>
            <el-table-column label="负责班级" width="150" v-if="activeTab === 'TEACHER'">
              <template #default="scope">
                <div v-if="teacherRelations[scope.row.id]">
                  <el-tag v-for="(item, idx) in getUniqueClasses(scope.row.id)" :key="idx" size="small" type="warning" style="margin: 2px;">
                    {{ item }}
                  </el-tag>
                </div>
                <span v-else style="color: #999;">-</span>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="80">
              <template #default="scope">
                <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
                  {{ scope.row.status === 1 ? '正常' : '禁用' }}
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

          <el-table :data="classList" style="width: 100%" v-loading="loading" v-if="activeTab === 'CLASS'">
            <el-table-column prop="id" label="ID" width="80" />
            <el-table-column prop="className" label="班级名称" />
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="scope">
                <el-button size="small" @click="showEditClassDialog(scope.row)">编辑</el-button>
                <el-button size="small" type="danger" @click="handleDeleteClass(scope.row)">删除</el-button>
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
        v-model="dialogVisible"
        :title="dialogTitle"
        width="600px"
    >
      <el-form :model="userForm" :rules="userRules" ref="userFormRef" label-width="100px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="userForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model="userForm.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="密码" prop="password" v-if="!userForm.id && userForm.role === 'ADMIN'">
          <el-input v-model="userForm.password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item label="班级" prop="className" v-if="userForm.role === 'STUDENT'">
          <el-select v-model="userForm.className" placeholder="请选择班级" style="width: 100%;">
            <el-option v-for="cls in classList" :key="cls.id" :label="cls.className" :value="cls.className" />
          </el-select>
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="userForm.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="userForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="讲授科目" v-if="userForm.role === 'TEACHER'">
          <el-input v-model="userForm.courseName" placeholder="请输入讲授科目" />
        </el-form-item>
        <el-form-item label="负责班级" v-if="userForm.role === 'TEACHER'">
          <el-select v-model="userForm.className" placeholder="请选择负责班级" style="width: 100%;">
            <el-option v-for="cls in classList" :key="cls.id" :label="cls.className" :value="cls.className" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="userForm.status">
            <el-radio :label="1">正常</el-radio>
            <el-radio :label="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog
        v-model="classDialogVisible"
        :title="classDialogTitle"
        width="500px"
    >
      <el-form :model="classForm" :rules="classRules" ref="classFormRef" label-width="100px">
        <el-form-item label="班级名称" prop="className">
          <el-input v-model="classForm.className" placeholder="请输入班级名称，例如：计算机2601班" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="classDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitClass" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog
        v-model="importDialogVisible"
        title="批量导入"
        width="500px"
    >
      <el-alert
          :title="activeTab === 'STUDENT' ? '学生Excel格式说明' : activeTab === 'TEACHER' ? '教师Excel格式说明' : '班级Excel格式说明'"
          type="info"
          :closable="false"
          style="margin-bottom: 20px;"
      >
        <p v-if="activeTab === 'STUDENT'">
          请按照以下列顺序准备Excel文件：<br>
          用户名 | 姓名 | 手机号 | 邮箱 | 班级<br>
          第一行为表头，从第二行开始为数据<br>
          示例：student001 | 张三 | 13800138001 | zhangsan@stu.com | 计算机2601班
        </p>
        <p v-else-if="activeTab === 'TEACHER'">
          请按照以下列顺序准备Excel文件：<br>
          用户名 | 姓名 | 手机号 | 邮箱 | 负责班级 | 讲授科目<br>
          第一行为表头，从第二行开始为数据<br>
          示例：teacher001 | 李教授 | 13800138001 | li@lab.com | 计算机2601班 | 数据库原理
        </p>
        <p v-else>
          请按照以下列顺序准备Excel文件：<br>
          班级名称<br>
          第一行为表头，从第二行开始为数据<br>
          示例：计算机2601班
        </p>
      </el-alert>

      <el-upload
          class="upload-demo"
          drag
          action="#"
          :auto-upload="false"
          :on-change="handleFileChange"
          :limit="1"
          accept=".xlsx,.xls"
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          拖拽文件到此处或 <em>点击上传</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">
            只能上传xlsx/xls文件
          </div>
        </template>
      </el-upload>

      <div v-if="importFile" style="margin-top: 20px;">
        <p>已选择文件：{{ importFile.name }}</p>
        <el-button type="primary" @click="handleImport" :loading="importLoading" style="margin-top: 10px;">
          开始导入
        </el-button>
      </div>

      <el-result
          v-if="importResult"
          :icon="importResult.success ? 'success' : 'error'"
          :title="importResult.success ? '导入成功' : '导入失败'"
          :sub-title="importResult.message"
      >
        <template #extra>
          <el-button type="primary" @click="importResult = null; importDialogVisible = false; loadUserList()">确定</el-button>
        </template>
      </el-result>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, Search, School } from '@element-plus/icons-vue'
import axios from 'axios'
import AdminSidebar from '../components/AdminSidebar.vue'

const router = useRouter()
const userName = ref(localStorage.getItem('name') || '管理员')
const loading = ref(false)
const submitLoading = ref(false)
const importLoading = ref(false)
const dialogVisible = ref(false)
const classDialogVisible = ref(false)
const importDialogVisible = ref(false)
const dialogTitle = ref('新增用户')
const classDialogTitle = ref('新增班级')
const userFormRef = ref(null)
const classFormRef = ref(null)
const activeTab = ref('STUDENT')
const searchKeyword = ref('')
const searchClassName = ref('')
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const importFile = ref(null)
const importResult = ref(null)
const classList = ref([])
const teacherRelations = ref({})

const userList = ref([])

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

const userForm = reactive({
  id: null,
  username: '',
  name: '',
  role: 'STUDENT',
  password: '',
  className: '',
  courseName: '',
  phone: '',
  email: '',
  status: 1
})

const classForm = reactive({
  id: null,
  className: ''
})

const userRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  className: [
    {
      required: true,
      message: '请选择班级',
      trigger: 'change',
      validator: (rule, value, callback) => {
        if (userForm.role === 'STUDENT' && !value) {
          callback(new Error('请选择班级'))
        } else {
          callback()
        }
      }
    }
  ]
}

const classRules = {
  className: [{ required: true, message: '请输入班级名称', trigger: 'blur' }]
}

const handleMenuSelect = (index) => {
  if (index === 'home') {
    router.push('/admin')
  } else if (index === 'user') {
    router.push('/admin/user')
  } else if (index === 'lab-info') {
    router.push('/admin/lab-info')
  } else if (index === 'approve-reservation') {
    router.push('/admin/approve-reservation')
  } else if (index === 'statistics') {
    router.push('/admin/statistics')
  } else if (index === 'system-management') {
    router.push('/admin/system-management')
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

const loadClassList = async () => {
  try {
    let response
    if (activeTab.value === 'CLASS') {
      const params = {
        pageNum: currentPage.value,
        pageSize: pageSize.value
      }
      if (searchKeyword.value) params.keyword = searchKeyword.value
      response = await axios.get('/api/classes/page', { params })
      if (response.data.code === 200) {
        classList.value = response.data.data.records
        total.value = response.data.data.total
      }
    } else {
      response = await axios.get('/api/classes')
      if (response.data.code === 200) {
        classList.value = response.data.data
      }
    }
  } catch (error) {
    console.error('加载班级列表失败', error)
  }
}

const loadUserList = async () => {
  if (activeTab.value === 'CLASS') {
    await loadClassList()
    return
  }

  loading.value = true
  try {
    let url = ''
    const params = {
      pageNum: currentPage.value,
      pageSize: pageSize.value
    }

    if (activeTab.value === 'STUDENT') {
      url = '/api/students/page'
      if (searchKeyword.value) params.keyword = searchKeyword.value
      if (searchClassName.value) params.className = searchClassName.value
    } else if (activeTab.value === 'TEACHER') {
      url = '/api/teachers/page'
      if (searchKeyword.value) params.keyword = searchKeyword.value
    } else {
      url = '/api/admins/page'
      if (searchKeyword.value) params.keyword = searchKeyword.value
    }

    const response = await axios.get(url, { params })
    if (response.data.code === 200) {
      userList.value = response.data.data.records.map(item => ({
        ...item,
        role: activeTab.value
      }))
      total.value = response.data.data.total

      if (activeTab.value === 'TEACHER') {
        loadTeacherRelations()
      }
    }
  } catch (error) {
    ElMessage.error('加载用户列表失败')
  } finally {
    loading.value = false
  }
}

const handleTabChange = () => {
  currentPage.value = 1
  searchKeyword.value = ''
  searchClassName.value = ''
  loadUserList()
}

const handleSearch = () => {
  currentPage.value = 1
  loadUserList()
}

const handleReset = () => {
  searchKeyword.value = ''
  searchClassName.value = ''
  currentPage.value = 1
  loadUserList()
}

const handlePageChange = (page) => {
  currentPage.value = page
  loadUserList()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  currentPage.value = 1
  loadUserList()
}

const showAddDialog = () => {
  dialogTitle.value = '新增用户'
  Object.assign(userForm, {
    id: null,
    username: '',
    name: '',
    role: activeTab.value,
    password: '',
    className: '',
    courseName: '',
    phone: '',
    email: '',
    status: 1
  })
  dialogVisible.value = true
}

const showEditDialog = async (row) => {
  dialogTitle.value = '编辑用户'
  Object.assign(userForm, row)

  if (row.role === 'TEACHER') {
    try {
      const response = await axios.get(`/api/teachers/relations/${row.id}`)
      if (response.data.code === 200 && response.data.data.length > 0) {
        userForm.className = response.data.data[0].className || ''
        userForm.courseName = response.data.data[0].courseName || ''
      }
    } catch (error) {
      console.error('加载教师关系失败', error)
    }
  }
  dialogVisible.value = true
}

const showEditClassDialog = (row) => {
  classDialogTitle.value = '编辑班级'
  Object.assign(classForm, row)
  classDialogVisible.value = true
}

const showAddClassDialog = () => {
  classDialogTitle.value = '新增班级'
  Object.assign(classForm, {
    id: null,
    className: ''
  })
  classDialogVisible.value = true
}

const handleSubmit = async () => {
  try {
    await userFormRef.value.validate()
    submitLoading.value = true

    let url = ''
    let method = userForm.id ? 'put' : 'post'

    if (userForm.role === 'STUDENT') {
      url = '/api/students'
    } else if (userForm.role === 'TEACHER') {
      url = '/api/teachers'
    } else {
      url = '/api/admins'
    }

    const userData = { ...userForm }
    delete userData.role
    delete userData.className
    delete userData.courseName

    const response = await axios[method](url, userData)
    if (response.data.code === 200) {
      if (userForm.role === 'TEACHER' && (userForm.className || userForm.courseName)) {
        const teacherId = userForm.id || response.data.data.id
        await axios.post('/api/teachers/relations', {
          teacherId: teacherId,
          className: userForm.className,
          courseName: userForm.courseName
        })
      }

      ElMessage.success(userForm.id ? '更新成功' : '新增成功')
      dialogVisible.value = false
      loadUserList()
    } else {
      ElMessage.error(response.data.message)
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('操作失败：' + (error.response?.data?.message || error.message))
    }
  } finally {
    submitLoading.value = false
  }
}

const handleSubmitClass = async () => {
  try {
    await classFormRef.value.validate()
    submitLoading.value = true

    let url = '/api/classes'
    let method = classForm.id ? 'put' : 'post'

    const response = await axios[method](url, classForm)
    if (response.data.code === 200) {
      ElMessage.success(classForm.id ? '更新成功' : '新增成功')
      classDialogVisible.value = false
      loadClassList()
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
    await ElMessageBox.confirm('确定要删除该用户吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    let url = ''
    if (row.role === 'STUDENT') {
      url = `/api/students/${row.id}`
    } else if (row.role === 'TEACHER') {
      url = `/api/teachers/${row.id}`
    } else {
      url = `/api/admins/${row.id}`
    }

    const response = await axios.delete(url)
    if (response.data.code === 200) {
      ElMessage.success('删除成功')
      loadUserList()
    } else {
      ElMessage.error(response.data.message)
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const handleDeleteClass = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除该班级吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const response = await axios.delete(`/api/classes/${row.id}`)
    if (response.data.code === 200) {
      ElMessage.success('删除成功')
      loadClassList()
    } else {
      ElMessage.error(response.data.message)
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

const showImportDialog = () => {
  importDialogVisible.value = true
  importFile.value = null
  importResult.value = null
}

const handleFileChange = (file) => {
  importFile.value = file.raw
  importResult.value = null
}

const handleImport = async () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择文件')
    return
  }

  importLoading.value = true
  const formData = new FormData()
  formData.append('file', importFile.value)

  try {
    let url = ''
    if (activeTab.value === 'STUDENT') {
      url = '/api/students/import'
    } else if (activeTab.value === 'TEACHER') {
      url = '/api/teachers/import'
    } else {
      url = '/api/classes/import'
    }

    const response = await axios.post(url, formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })

    if (response.data.code === 200) {
      importResult.value = {
        success: true,
        message: `成功导入 ${response.data.data} 条数据`
      }
      importFile.value = null
    } else {
      importResult.value = {
        success: false,
        message: response.data.message
      }
    }
  } catch (error) {
    importResult.value = {
      success: false,
      message: '导入失败，请检查文件格式'
    }
  } finally {
    importLoading.value = false
  }
}

const loadTeacherRelations = async () => {
  const relations = {}
  for (const user of userList.value) {
    try {
      const response = await axios.get(`/api/teachers/relations/${user.id}`)
      if (response.data.code === 200) {
        relations[user.id] = response.data.data
      }
    } catch (error) {
      console.error(`加载教师${user.id}的关系失败`, error)
    }
  }
  teacherRelations.value = relations
}

const getUniqueCourses = (teacherId) => {
  const relations = teacherRelations.value[teacherId] || []
  const courses = [...new Set(relations.map(r => r.courseName).filter(Boolean))]
  return courses
}

const getUniqueClasses = (teacherId) => {
  const relations = teacherRelations.value[teacherId] || []
  const classes = [...new Set(relations.map(r => r.className).filter(Boolean))]
  return classes
}

onMounted(() => {
  loadClassList()
  loadUserList()
  loadTeacherRelations()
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
