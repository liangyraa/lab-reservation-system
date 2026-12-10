<template>
  <div class="upload-report-container">
    <!-- 顶部统计面板 -->
    <el-row :gutter="20" class="stats-row mb-20">
      <el-col :span="8">
        <el-card shadow="hover" class="stat-card total-card">
          <div class="stat-content">
            <div class="stat-icon"><el-icon><Document /></el-icon></div>
            <div class="stat-info">
              <div class="stat-num">{{ availableTasks.length }}</div>
              <div class="stat-label">总任务数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover" class="stat-card pending-card">
          <div class="stat-content">
            <div class="stat-icon"><el-icon><Clock /></el-icon></div>
            <div class="stat-info">
              <div class="stat-num">{{ pendingCount }}</div>
              <div class="stat-label">待提交</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover" class="stat-card success-card">
          <div class="stat-content">
            <div class="stat-icon"><el-icon><CircleCheck /></el-icon></div>
            <div class="stat-info">
              <div class="stat-num">{{ submittedCount }}</div>
              <div class="stat-label">已完成</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 任务列表 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span class="header-title">
            <el-icon><List /></el-icon>
            待完成报告任务
          </span>
        </div>
      </template>

      <el-table
        :data="availableTasks"
        v-loading="taskLoading"
        border
        stripe
        :header-cell-style="{background: '#f8f9fa', color: '#606266', fontWeight: 'bold'}"
        class="modern-table"
      >
        <el-table-column label="任务标题" prop="title" min-width="200">
          <template #default="{ row }">
            <div class="task-title-cell">
              <el-tag effect="plain" size="small" class="mr-5">
                <el-icon><Document /></el-icon>
              </el-tag>
              <span class="title-text">{{ row.title }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="布置教师" prop="teacherName" width="140">
          <template #default="{ row }">
            <div class="teacher-cell">
              <el-avatar :size="26" style="margin-right: 8px; background: #409eff">{{ row.teacherName[0] }}</el-avatar>
              {{ row.teacherName }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="截止时间" width="180">
          <template #default="{ row }">
            <div class="time-cell" :class="{'urgent': isUrgent(row.deadline)}">
              <el-icon><Calendar /></el-icon>
              {{ formatDateTime(row.deadline) }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="任务说明" prop="description" min-width="200" show-overflow-tooltip />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag
              v-if="row.isExpired"
              type="danger"
              effect="dark"
              round
              size="large"
            >
              已超时
            </el-tag>
            <el-tag
              v-else-if="row.isSubmitted"
              type="success"
              effect="dark"
              round
              size="large"
            >
              已提交
            </el-tag>
            <el-tag
              v-else
              type="warning"
              effect="dark"
              round
              size="large"
            >
              待提交
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" align="center">
          <template #default="{ row }">
            <el-button
              v-if="!row.isSubmitted && !row.isExpired"
              type="primary"
              size="small"
              @click="openUploadDialog(row)"
              :icon="Upload"
            >
              上传报告
            </el-button>
            <el-button
              v-else-if="row.isSubmitted"
              type="success"
              size="small"
              disabled
              :icon="CircleCheck"
            >
              提交完成
            </el-button>
            <el-button
              v-else
              type="danger"
              size="small"
              disabled
            >
              已超时
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 其他 Dialog 保持不变 -->
    <el-dialog v-model="previewDialogVisible" title="查看已提交报告" width="800px">
      <div class="preview-dialog-content">
        <div class="submitted-images">
          <el-image
            v-for="(url, index) in submittedImageUrls"
            :key="index"
            :src="url"
            :preview-src-list="submittedImageUrls"
            :initial-index="index"
            fit="contain"
            class="submitted-image"
          />
        </div>
      </div>
      <template #footer>
        <el-button @click="previewDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="uploadDialogVisible" title="上传实验报告" width="600px">
      <div class="upload-info" v-if="currentTask">
        <p><strong>任务标题：</strong>{{ currentTask.title }}</p>
        <p><strong>截止时间：</strong>{{ formatDateTime(currentTask.deadline) }}</p>
        <p><strong>任务说明：</strong>{{ currentTask.description }}</p>
      </div>

      <el-form :model="uploadForm" label-width="100px" style="margin-top: 20px">
        <el-form-item label="报告标题" required>
          <el-input v-model="uploadForm.title" placeholder="请输入报告标题" />
        </el-form-item>
        <el-form-item label="选择图片" required>
          <el-upload
              class="upload-demo"
              drag
              :auto-upload="false"
              :on-change="handleFileChange"
              :on-remove="handleFileRemove"
              :file-list="fileList"
              accept="image/*"
              multiple
          >
            <el-icon class="el-icon--upload"><upload-filled /></el-icon>
            <div class="el-upload__text">
              拖拽文件到此处或 <em>点击上传</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">支持 jpg/png 格式，可上传多张图片</div>
            </template>
          </el-upload>
        </el-form-item>
        <el-form-item>
          <div class="preview-container" v-if="previewUrls.length > 0">
            <el-image
                v-for="(url, index) in previewUrls"
                :key="index"
                :src="url"
                :preview-src-list="previewUrls"
                class="preview-image"
            />
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="uploadDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReport" :loading="submitLoading">提交报告</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled, Document, Clock, CircleCheck, List, Calendar, Upload } from '@element-plus/icons-vue'
import axios from 'axios'

const taskList = ref([])
const myReports = ref([])
const taskLoading = ref(false)
const uploadDialogVisible = ref(false)
const previewDialogVisible = ref(false)
const submitLoading = ref(false)
const currentTask = ref(null)
const fileList = ref([])
const previewUrls = ref([])
const submittedImageUrls = ref([])

const uploadForm = reactive({
  title: '',
  taskId: null,
  files: []
})

const availableTasks = computed(() => {
  const now = new Date()
  return taskList.value.map(task => {
    const submitted = myReports.value.find(r => r.taskId === task.id)
    const deadline = new Date(task.deadline)
    const isExpired = !submitted && deadline < now

    return {
      ...task,
      isSubmitted: !!submitted,
      isExpired: isExpired
    }
  })
})

const pendingCount = computed(() => availableTasks.value.filter(t => !t.isSubmitted && !t.isExpired).length)
const submittedCount = computed(() => availableTasks.value.filter(t => t.isSubmitted).length)

const isUrgent = (deadline) => {
  if (!deadline) return false
  const diff = new Date(deadline) - new Date()
  return diff > 0 && diff < 24 * 60 * 60 * 1000
}

const isExpired = (deadline) => {
  if (!deadline) return false
  return new Date() > new Date(deadline)
}

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

const loadTasks = async () => {
  taskLoading.value = true
  try {
    let className = ''
    const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
    className = userInfo.className

    if (!className) {
      const response = await axios.get('/api/students/me')
      if (response.data.code === 200) {
        className = response.data.data.className
        if (className) {
          const updatedUserInfo = { ...userInfo, className }
          localStorage.setItem('userInfo', JSON.stringify(updatedUserInfo))
        }
      }
    }

    if (!className) {
      ElMessage.error('无法获取班级信息')
      return
    }

    const response = await axios.get(`/api/report-tasks/class/${encodeURIComponent(className)}`)
    if (response.data.code === 200) {
      taskList.value = response.data.data || []
    }
  } catch (error) {
    ElMessage.error('加载任务列表失败')
  } finally {
    taskLoading.value = false
  }
}

const loadMyReports = async () => {
  try {
    const response = await axios.get('/api/reports/my')
    if (response.data.code === 200) {
      myReports.value = response.data.data || []
    }
  } catch (error) {
    console.error('加载我的报告失败')
  }
}

const openUploadDialog = async (task) => {
  if (task.isExpired) {
    ElMessage.error('该任务已超时，无法上传报告')
    return
  }

  currentTask.value = task
  uploadForm.title = task.title
  uploadForm.taskId = task.id
  uploadForm.files = []
  fileList.value = []
  previewUrls.value = []
  uploadDialogVisible.value = true
}

const handleFileChange = (file, files) => {
  fileList.value = files
  uploadForm.files = files.map(f => f.raw)
  previewUrls.value = files.map(f => URL.createObjectURL(f.raw))
}

const handleFileRemove = (file, files) => {
  fileList.value = files
  uploadForm.files = files.map(f => f.raw)
  previewUrls.value = files.map(f => URL.createObjectURL(f.raw))
}

const submitReport = async () => {
  if (!uploadForm.title || uploadForm.files.length === 0) {
    ElMessage.warning('请填写报告标题并上传图片')
    return
  }

  submitLoading.value = true
  const formData = new FormData()
  uploadForm.files.forEach(file => {
    formData.append('files', file)
  })
  formData.append('title', uploadForm.title)
  formData.append('taskId', uploadForm.taskId)

  try {
    const response = await axios.post('/api/reports/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      }
    })
    if (response.data.code === 200) {
      ElMessage.success('报告提交成功')
      uploadDialogVisible.value = false
      loadTasks()
      loadMyReports()
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '提交失败')
  } finally {
    submitLoading.value = false
  }
}

const viewSubmitted = async (task) => {
  try {
    const response = await axios.get(`/api/reports/task/${task.id}`)
    if (response.data.code === 200) {
      const reports = response.data.data || []
      if (reports.length > 0) {
        const report = reports[0]
        if (report.filePath) {
          submittedImageUrls.value = report.filePath.split(',').map(path => getImageUrl(path))
          previewDialogVisible.value = true
        } else {
          ElMessage.warning('未找到提交的报告')
        }
      } else {
        ElMessage.warning('未找到提交的报告')
      }
    }
  } catch (error) {
    console.error('加载报告失败', error)
    ElMessage.error('加载报告失败')
  }
}

const getImageUrl = (filePath) => {
  if (!filePath) return ''
  let cleanPath = filePath.replace(/\\/g, '/').replace(/^\.\//, '')
  return `/${cleanPath}`
}

const formatDateTime = (datetime) => {
  if (!datetime) return '-'
  return datetime.replace('T', ' ').substring(0, 19)
}

onMounted(() => {
  loadTasks()
  loadMyReports()
})
</script>

<style scoped>
.upload-report-container {
  padding: 0;
}
.mb-20 { margin-bottom: 20px; }
.mr-5 { margin-right: 5px; }

.stats-row {
  margin-bottom: 20px;
}
.stat-card {
  border-radius: 12px;
  border: none;
  transition: all 0.3s;
}
.stat-card:hover {
  transform: translateY(-5px);
}
.stat-content {
  display: flex;
  align-items: center;
  gap: 15px;
}
.stat-icon {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: #fff;
}
.total-card .stat-icon { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); }
.pending-card .stat-icon { background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%); }
.success-card .stat-icon { background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%); }
.stat-num {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
}
.stat-label {
  font-size: 14px;
  color: #909399;
}

.table-card {
  border-radius: 12px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.header-title {
  font-size: 18px;
  font-weight: bold;
  color: #303133;
  display: flex;
  align-items: center;
  gap: 8px;
}
.modern-table {
  border-radius: 8px;
}
.task-title-cell {
  display: flex;
  align-items: center;
}
.title-text {
  font-weight: 600;
}
.teacher-cell {
  display: flex;
  align-items: center;
}
.time-cell {
  display: flex;
  align-items: center;
  gap: 5px;
  color: #606266;
}
.time-cell.urgent {
  color: #f56c6c;
  font-weight: bold;
}
.time-cell.expired {
  color: #f56c6c;
  font-weight: bold;
}

.preview-container {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.preview-image {
  width: 100px;
  height: 100px;
  border-radius: 8px;
  object-fit: cover;
  border: 2px solid #ebeef5;
}
.upload-info {
  background: #f5f7fa;
  padding: 15px;
  border-radius: 8px;
  border-left: 4px solid #409eff;
}
.upload-info p {
  margin: 8px 0;
  color: #606266;
}
.preview-dialog-content {
  max-height: 600px;
  overflow-y: auto;
}
.submitted-images {
  display: flex;
  flex-direction: column;
  gap: 15px;
}
.submitted-image {
  width: 100%;
  max-height: 500px;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
  cursor: pointer;
}
</style>
