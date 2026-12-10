<template>
  <div class="student-review-result-container">
    <el-card>
      <template #header><span>我的报告批改结果</span></template>

      <el-table :data="reportList" v-loading="loading" border stripe>
        <el-table-column label="任务标题" prop="taskTitle" />
        <el-table-column label="报告标题" prop="title" />
        <el-table-column label="提交时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.submitTime) }}</template>
        </el-table-column>
        <el-table-column label="批改时间" width="180">
          <template #default="{ row }">{{ row.reviewTime ? formatDateTime(row.reviewTime) : '-' }}</template>
        </el-table-column>
        <el-table-column label="评分" width="80">
          <template #default="{ row }">
            <span v-if="row.score !== null" style="color: #409eff; font-weight: bold; font-size: 16px;">{{ row.score }}</span>
            <span v-else style="color: #909399;">待批改</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'REVIEWED' ? 'success' : 'warning'">
              {{ row.status === 'REVIEWED' ? '已批改' : '待批改' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="viewDetail(row)">查看详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="detailDialogVisible" title="报告详情" width="700px">
      <div class="detail-content">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="任务标题">{{ currentReport.taskTitle }}</el-descriptions-item>
          <el-descriptions-item label="报告标题">{{ currentReport.title }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ formatDateTime(currentReport.submitTime) }}</el-descriptions-item>
          <el-descriptions-item label="批改时间">{{ currentReport.reviewTime ? formatDateTime(currentReport.reviewTime) : '-' }}</el-descriptions-item>
          <el-descriptions-item label="评分">
            <span v-if="currentReport.score !== null" style="color: #409eff; font-weight: bold; font-size: 18px;">{{ currentReport.score }}</span>
            <span v-else style="color: #909399;">待批改</span>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="currentReport.status === 'REVIEWED' ? 'success' : 'warning'">
              {{ currentReport.status === 'REVIEWED' ? '已批改' : '待批改' }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="currentReport.comment" class="comment-section">
          <h4>教师评语：</h4>
          <div class="comment-content">{{ currentReport.comment }}</div>
        </div>

        <div class="image-section">
          <h4>报告图片：</h4>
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
          <div v-else>暂无图片</div>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="previewDialogVisible" title="图片预览" width="800px">
      <img :src="previewImageUrl" alt="预览图片" style="width: 100%" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const reportList = ref([])
const loading = ref(false)
const detailDialogVisible = ref(false)
const previewDialogVisible = ref(false)
const currentReport = ref({})
const previewImageUrl = ref('')
const reportImageUrls = ref([])

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

const loadReports = async () => {
  loading.value = true
  try {
    const response = await axios.get('/api/reports/my')
    if (response.data.code === 200) {
      const reports = response.data.data || []
      const taskMap = {}

      for (const report of reports) {
        if (!taskMap[report.taskId]) {
          const taskResponse = await axios.get(`/api/report-tasks/${report.taskId}`)
          if (taskResponse.data.code === 200 && taskResponse.data.data) {
            taskMap[report.taskId] = taskResponse.data.data.title
          }
        }
      }

      reportList.value = reports.map(report => ({
        ...report,
        taskTitle: taskMap[report.taskId] || '-'
      }))
    }
  } catch (error) {
    console.error('加载报告列表失败', error)
    ElMessage.error('加载报告列表失败')
  } finally {
    loading.value = false
  }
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

const previewImage = (filePath) => {
  if (!filePath) return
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
  let cleanPath = filePath.replace(/\\/g, '/').replace(/^\.\//, '')
  return `/${cleanPath}`
}

const formatDateTime = (datetime) => {
  if (!datetime) return '-'
  return datetime.replace('T', ' ').substring(0, 19)
}

onMounted(() => {
  loadReports()
})
</script>

<style scoped>
.student-review-result-container {
  padding: 0;
}
.detail-content {
  max-height: 600px;
  overflow-y: auto;
}
.comment-section {
  margin-top: 20px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 4px;
}
.comment-section h4 {
  margin: 0 0 10px 0;
  color: #303133;
}
.comment-content {
  line-height: 1.8;
  color: #606266;
}
.image-section {
  margin-top: 20px;
}
.image-section h4 {
  margin: 0 0 10px 0;
  color: #303133;
}
.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.report-image-item {
  width: 150px;
  height: 150px;
  border: 1px solid #eee;
  border-radius: 4px;
  cursor: pointer;
}
</style>
