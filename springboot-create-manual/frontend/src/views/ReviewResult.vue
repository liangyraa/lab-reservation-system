<template>
  <div class="review-result-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>我的批改记录</span>
          <el-select v-model="filterStatus" placeholder="筛选状态" style="width: 150px" @change="loadReviewRecords">
            <el-option label="全部" value="" />
            <el-option label="待批改" value="PENDING" />
            <el-option label="已批改" value="REVIEWED" />
          </el-select>
        </div>
      </template>

      <el-table :data="reviewRecords" v-loading="loading" border stripe>
        <el-table-column label="任务标题" prop="taskTitle" />
        <el-table-column label="学号" prop="studentUsername" width="120" />
        <el-table-column label="姓名" prop="studentName" width="100" />
        <el-table-column label="班级" prop="studentClass" width="120" />
        <el-table-column label="报告标题" prop="title" />
        <el-table-column label="提交时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.submitTime) }}</template>
        </el-table-column>
        <el-table-column label="批改时间" width="180">
          <template #default="{ row }">{{ row.reviewTime ? formatDateTime(row.reviewTime) : '-' }}</template>
        </el-table-column>
        <el-table-column label="评分" width="80">
          <template #default="{ row }">
            <span v-if="row.score !== null" style="color: #409eff; font-weight: bold;">{{ row.score }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'PENDING' ? 'warning' : 'success'">
              {{ row.status === 'PENDING' ? '待批改' : '已批改' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING'" type="primary" size="small" @click="openReviewDialog(row)">批改</el-button>
            <el-button v-else type="success" size="small" @click="viewDetail(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="reviewDialogVisible" title="批改报告" width="700px">
      <div class="review-content">
        <div class="report-info">
          <p><strong>学生：</strong>{{ currentReport.studentUsername }} {{ currentReport.studentName }}</p>
          <p><strong>班级：</strong>{{ currentReport.studentClass }}</p>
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

    <el-dialog v-model="detailDialogVisible" title="批改详情" width="700px">
      <div class="review-content">
        <div class="report-info">
          <p><strong>学生：</strong>{{ currentReport.studentUsername }} {{ currentReport.studentName }}</p>
          <p><strong>班级：</strong>{{ currentReport.studentClass }}</p>
          <p><strong>报告标题：</strong>{{ currentReport.title }}</p>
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
        <div class="review-info">
          <p><strong>评分：</strong><span style="color: #409eff; font-weight: bold; font-size: 18px;">{{ currentReport.score }}</span></p>
          <p><strong>评语：</strong>{{ currentReport.comment || '无' }}</p>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const reviewRecords = ref([])
const loading = ref(false)
const filterStatus = ref('')
const reviewDialogVisible = ref(false)
const detailDialogVisible = ref(false)
const currentReport = ref({})
const reportImageUrls = ref([])

const reviewForm = reactive({
  score: 80,
  comment: ''
})

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

const loadReviewRecords = async () => {
  loading.value = true
  try {
    const response = await axios.get('/api/report-tasks/my')
    if (response.data.code === 200) {
      const tasks = response.data.data || []
      const allReports = []

      for (const task of tasks) {
        const reportsResponse = await axios.get(`/api/reports/task/${task.id}`)
        if (reportsResponse.data.code === 200) {
          const reports = (reportsResponse.data.data || []).map(report => ({
            ...report,
            taskTitle: task.title
          }))
          allReports.push(...reports)
        }
      }

      if (filterStatus.value) {
        reviewRecords.value = allReports.filter(r => r.status === filterStatus.value)
      } else {
        reviewRecords.value = allReports
      }
    }
  } catch (error) {
    ElMessage.error('加载批改记录失败')
  } finally {
    loading.value = false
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

const viewDetail = (report) => {
  currentReport.value = report
  if (report.filePath) {
    reportImageUrls.value = report.filePath.split(',').map(p => getImageUrl(p))
  } else {
    reportImageUrls.value = []
  }
  detailDialogVisible.value = true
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
      loadReviewRecords()
    } else {
      ElMessage.error(response.data.message || '批改失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '批改失败')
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

onMounted(() => {
  loadReviewRecords()
})
</script>

<style scoped>
.review-result-container {
  padding: 0;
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
.review-info {
  margin-top: 20px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 4px;
}
.review-info p {
  margin: 8px 0;
}
</style>
