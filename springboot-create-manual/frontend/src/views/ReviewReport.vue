<template>
  <div class="review-report-container">
    <el-card class="task-card">
      <template #header>
        <div class="card-header">
          <span>选择要批改的报告任务</span>
          <el-button type="primary" @click="showCreateDialog = true">布置新任务</el-button>
        </div>
      </template>

      <el-table :data="taskList" v-loading="taskLoading" border stripe>
        <el-table-column label="任务标题" prop="title" />
        <el-table-column label="班级" prop="className" width="120" />
        <el-table-column label="截止时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.deadline) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getTaskStatusType(row)" :effect="getTaskStatusEffect(row)">
              {{ getTaskStatusText(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="380">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="viewTaskReports(row)">查看报告</el-button>
            <el-button type="warning" size="small" @click="viewUnsubmitted(row)">未交名单</el-button>
            <el-button type="success" size="small" @click="openEditDeadlineDialog(row)">修改截止时间</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card v-if="selectedTask" class="reports-card">
      <template #header>
        <div class="card-header">
          <span>{{ selectedTask.title }} - 学生报告列表</span>
          <el-button size="small" @click="selectedTask = null">返回任务列表</el-button>
        </div>
      </template>

      <el-table :data="reportList" v-loading="reportLoading" border stripe>
        <el-table-column label="学号" prop="studentUsername" width="120" />
        <el-table-column label="姓名" prop="studentName" width="100" />
        <el-table-column label="班级" prop="studentClass" width="120" />
        <el-table-column label="报告标题" prop="title" />
        <el-table-column label="提交时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.submitTime) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'PENDING' ? 'warning' : 'success'">
              {{ row.status === 'PENDING' ? '待批改' : '已批改' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" type="primary" size="small" @click="openReviewDialog(row)">批改</el-button>
            <el-button v-else type="success" size="small" @click="viewReportDetail(row)">查看</el-button>
            <el-button size="small" @click="previewImage(row.filePath)">预览图片</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showCreateDialog" title="布置报告任务" width="600px">
      <el-form :model="taskForm" :rules="taskRules" ref="taskFormRef" label-width="100px">
        <el-form-item label="班级" prop="className">
          <el-select v-model="taskForm.className" placeholder="请选择班级" style="width: 100%">
            <el-option v-for="cls in classList" :key="cls.className" :label="cls.className" :value="cls.className" />
          </el-select>
        </el-form-item>
        <el-form-item label="任务标题" prop="title">
          <el-input v-model="taskForm.title" placeholder="请输入任务标题" />
        </el-form-item>
        <el-form-item label="任务说明" prop="description">
          <el-input v-model="taskForm.description" type="textarea" :rows="4" placeholder="请输入任务说明" />
        </el-form-item>
        <el-form-item label="截止时间" prop="deadline">
          <el-date-picker
              v-model="taskForm.deadline"
              type="datetime"
              placeholder="选择截止时间"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" @click="submitTask">发布任务</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editDeadlineDialogVisible" title="修改截止时间" width="500px">
      <el-form :model="editDeadlineForm" label-width="100px">
        <el-form-item label="任务标题">
          <el-input v-model="editDeadlineForm.title" disabled />
        </el-form-item>
        <el-form-item label="当前截止时间">
          <el-input v-model="editDeadlineForm.currentDeadline" disabled />
        </el-form-item>
        <el-form-item label="新截止时间" required>
          <el-date-picker
              v-model="editDeadlineForm.newDeadline"
              type="datetime"
              placeholder="选择新的截止时间"
              value-format="YYYY-MM-DD HH:mm:ss"
              style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDeadlineDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEditDeadline">确认修改</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reviewDialogVisible" title="批改报告" width="700px">
      <div class="review-content">
        <div class="report-info">
          <p><strong>学生：</strong>{{ currentReport.studentName }}</p>
          <p><strong>标题：</strong>{{ currentReport.title }}</p>
          <p><strong>提交时间：</strong>{{ formatDateTime(currentReport.submitTime) }}</p>
        </div>
        <div class="image-preview">
          <p><strong>报告图片：</strong></p>
          <div v-if="reportImageUrls.length > 0" class="image-list">
            <el-image
              v-for="(url, index) in reportImageUrls"
              :key="index"
              :src="url"
              :preview-src-list="reportImageUrls"
              :initial-index="index"
              fit="contain"
              class="report-image-item"
            />
          </div>
          <div v-else style="color: #999;">暂无图片</div>
        </div>
        <el-form :model="reviewForm" label-width="80px" class="review-form">
          <el-form-item label="评分">
            <el-input-number v-model="reviewForm.score" :min="0" :max="100" style="width: 100%" />
          </el-form-item>
          <el-form-item label="评语">
            <el-input v-model="reviewForm.comment" type="textarea" :rows="4" placeholder="请输入评语" />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="reviewDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReview">提交批改</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="previewDialogVisible" title="图片预览" width="800px">
      <img :src="previewImageUrl" alt="预览图片" style="width: 100%" />
    </el-dialog>

    <el-dialog v-model="previewMultiDialogVisible" title="图片预览" width="800px">
      <el-carousel :initial-index="previewImageCurrentIndex" height="400px" indicator-position="outside">
        <el-carousel-item v-for="(url, index) in previewImageUrls" :key="index">
          <img :src="url" alt="预览图片" style="width: 100%; height: 100%; object-fit: contain;" />
        </el-carousel-item>
      </el-carousel>
    </el-dialog>

    <el-dialog v-model="unsubmittedDialogVisible" :title="`${currentTaskTitle} - 未交名单`" width="600px">
      <div v-if="unsubmittedList.length > 0">
        <el-alert :title="`共 ${unsubmittedList.length} 人未提交`" type="warning" :closable="false" style="margin-bottom: 15px" />
        <el-table :data="unsubmittedList" border stripe max-height="400">
          <el-table-column label="学号" prop="username" width="120" />
          <el-table-column label="姓名" prop="name" width="100" />
          <el-table-column label="班级" prop="className" />
        </el-table>
      </div>
      <el-empty v-else description="所有学生均已提交" />
      <template #footer>
        <el-button @click="unsubmittedDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const taskList = ref([])
const taskLoading = ref(false)
const reportList = ref([])
const reportLoading = ref(false)
const selectedTask = ref(null)
const showCreateDialog = ref(false)
const reviewDialogVisible = ref(false)
const previewDialogVisible = ref(false)
const previewMultiDialogVisible = ref(false)
const previewImageCurrentIndex = ref(0)
const previewImageUrls = ref([])
const taskFormRef = ref(null)
const currentReport = ref({})
const previewImageUrl = ref('')
const reportImageUrls = ref([])
const classList = ref([])
const unsubmittedDialogVisible = ref(false)
const unsubmittedList = ref([])
const currentTaskTitle = ref('')
const editDeadlineDialogVisible = ref(false)

const taskForm = reactive({
  className: '',
  title: '',
  description: '',
  deadline: ''
})

const editDeadlineForm = reactive({
  taskId: null,
  title: '',
  currentDeadline: '',
  newDeadline: ''
})

const reviewForm = reactive({
  score: 80,
  comment: ''
})

const taskRules = {
  className: [{ required: true, message: '请选择班级', trigger: 'change' }],
  title: [{ required: true, message: '请输入任务标题', trigger: 'blur' }],
  deadline: [{ required: true, message: '请选择截止时间', trigger: 'change' }]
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
    const response = await axios.get('/api/report-tasks/my')
    if (response.data.code === 200) {
      taskList.value = response.data.data || []
    }
  } catch (error) {
    ElMessage.error('加载任务列表失败')
  } finally {
    taskLoading.value = false
  }
}

const getTaskStatusText = (task) => {
  const deadline = new Date(task.deadline)
  const now = new Date()
  if (now > deadline) {
    return '已截止'
  }
  return task.status === 0 ? '进行中' : '已结束'
}

const getTaskStatusType = (task) => {
  const deadline = new Date(task.deadline)
  const now = new Date()
  if (now > deadline) {
    return 'danger'
  }
  return task.status === 0 ? 'success' : 'info'
}

const getTaskStatusEffect = (task) => {
  const deadline = new Date(task.deadline)
  const now = new Date()
  if (now > deadline) {
    return 'dark'
  }
  return 'plain'
}

const loadClasses = async () => {
  try {
    const response = await axios.get('/api/classes')
    if (response.data.code === 200) {
      classList.value = response.data.data || []
    }
  } catch (error) {
    console.error('加载班级列表失败')
  }
}

const viewUnsubmitted = async (task) => {
  currentTaskTitle.value = task.title
  try {
    const response = await axios.get(`/api/report-tasks/${task.id}/unsubmitted`)
    if (response.data.code === 200) {
      unsubmittedList.value = response.data.data || []
      unsubmittedDialogVisible.value = true
    }
  } catch (error) {
    ElMessage.error('加载未交名单失败')
  }
}

const viewTaskReports = async (task) => {
  selectedTask.value = task
  reportLoading.value = true
  try {
    const response = await axios.get(`/api/reports/task/${task.id}`)
    if (response.data.code === 200) {
      reportList.value = response.data.data || []
    }
  } catch (error) {
    ElMessage.error('加载报告列表失败')
  } finally {
    reportLoading.value = false
  }
}

const submitTask = async () => {
  if (!taskFormRef.value) return
  await taskFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        const response = await axios.post('/api/report-tasks', taskForm)
        if (response.data.code === 200) {
          ElMessage.success('任务发布成功')
          showCreateDialog.value = false
          resetTaskForm()
          loadTasks()
        } else {
          ElMessage.error(response.data.message || '发布失败')
        }
      } catch (error) {
        ElMessage.error(error.response?.data?.message || '发布失败')
      }
    }
  })
}

const openEditDeadlineDialog = (task) => {
  editDeadlineForm.taskId = task.id
  editDeadlineForm.title = task.title
  editDeadlineForm.currentDeadline = formatDateTime(task.deadline)
  editDeadlineForm.newDeadline = ''
  editDeadlineDialogVisible.value = true
}

const submitEditDeadline = async () => {
  if (!editDeadlineForm.newDeadline) {
    ElMessage.warning('请选择新的截止时间')
    return
  }

  try {
    const response = await axios.put(`/api/report-tasks/${editDeadlineForm.taskId}/deadline`, null, {
      params: { deadline: editDeadlineForm.newDeadline }
    })
    if (response.data.code === 200) {
      ElMessage.success('截止时间修改成功')
      editDeadlineDialogVisible.value = false
      loadTasks()
    } else {
      ElMessage.error(response.data.message || '修改失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '修改失败')
  }
}

const openReviewDialog = (report) => {
  currentReport.value = report
  reviewForm.score = 80
  reviewForm.comment = ''
  if (report.filePath) {
    reportImageUrls.value = report.filePath.split(',').map(p => getImageUrl(p))
  } else {
    reportImageUrls.value = []
  }
  reviewDialogVisible.value = true
}

const submitReview = async () => {
  try {
    const response = await axios.post('/api/reports/review', {
      id: currentReport.value.id,
      score: reviewForm.score,
      comment: reviewForm.comment
    })
    if (response.data.code === 200) {
      ElMessage.success('批改成功')
      reviewDialogVisible.value = false
      viewTaskReports(selectedTask.value)
    } else {
      ElMessage.error(response.data.message || '批改失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '批改失败')
  }
}

const viewReportDetail = (report) => {
  currentReport.value = report
  reviewForm.score = report.score
  reviewForm.comment = report.comment || ''
  if (report.filePath) {
    reportImageUrls.value = report.filePath.split(',').map(p => getImageUrl(p))
  } else {
    reportImageUrls.value = []
  }
  reviewDialogVisible.value = true
}

const previewImage = (filePath) => {
  if (!filePath) {
    ElMessage.warning('暂无图片')
    return
  }
  const urls = filePath.split(',').map(p => getImageUrl(p))
  if (urls.length > 1) {
    previewImageUrls.value = urls
    previewMultiDialogVisible.value = true
  } else {
    previewImageUrl.value = urls[0]
    previewDialogVisible.value = true
  }
}

const getImageUrl = (filePath) => {
  if (!filePath) return ''
  let cleanPath = filePath.replace(/\\/g, '/')
  if (cleanPath.startsWith('/')) {
    return cleanPath
  }
  return '/' + cleanPath
}

const formatDateTime = (datetime) => {
  if (!datetime) return '-'
  return datetime.replace('T', ' ').substring(0, 19)
}

const resetTaskForm = () => {
  taskForm.className = ''
  taskForm.title = ''
  taskForm.description = ''
  taskForm.deadline = ''
}

onMounted(() => {
  loadTasks()
  loadClasses()
})
</script>

<style scoped>
.review-report-container {
  padding: 0;
}
.task-card {
  margin-bottom: 20px;
}
.reports-card {
  margin-top: 20px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.review-content {
  max-height: 600px;
  overflow-y: auto;
}
.report-info {
  margin-bottom: 20px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 4px;
}
.report-info p {
  margin: 8px 0;
}
.image-preview {
  margin-bottom: 20px;
}
.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 10px;
}
.report-image-item {
  width: 150px;
  height: 150px;
  border: 1px solid #eee;
  border-radius: 4px;
  cursor: pointer;
}
.review-form {
  margin-top: 20px;
}
</style>
