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
          <el-breadcrumb-item>系统管理功能</el-breadcrumb-item>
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
              <h3>公章管理</h3>
            </div>
          </template>

          <el-alert
              title="公章上传说明"
              type="info"
              description="上传的公章图片将显示在制式审批单的底部。建议上传透明背景的PNG格式公章，尺寸建议为200x200像素。"
              :closable="false"
              style="margin-bottom: 20px;"
          />

          <div class="seal-container">
            <div class="seal-preview" v-if="sealImageUrl">
              <h4>当前公章</h4>
              <img :src="sealImageUrl" alt="公章预览" class="seal-image" />
              <el-button type="danger" @click="deleteSeal" style="margin-top: 15px;">删除公章</el-button>
            </div>

            <el-upload
                v-else
                class="seal-uploader"
                :action="uploadUrl"
                :headers="uploadHeaders"
                :show-file-list="false"
                :on-success="handleUploadSuccess"
                :on-error="handleUploadError"
                :before-upload="beforeUpload"
                accept="image/png,image/jpeg,image/jpg"
            >
              <div class="upload-area">
                <el-icon class="upload-icon"><Upload /></el-icon>
                <div class="upload-text">点击上传公章</div>
                <div class="upload-hint">支持 PNG、JPG 格式，文件大小不超过 3MB</div>
              </div>
            </el-upload>
          </div>
        </el-card>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, Upload } from '@element-plus/icons-vue'
import axios from 'axios'
import AdminSidebar from '../components/AdminSidebar.vue'

const router = useRouter()
const userName = ref(localStorage.getItem('name') || '管理员')
const sealImageUrl = ref('')

const uploadUrl = computed(() => {
  return axios.defaults.baseURL ? axios.defaults.baseURL + '/api/system/seal' : '/api/system/seal'
})

const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { 'Authorization': 'Bearer ' + token } : {}
})

axios.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers['Authorization'] = 'Bearer ' + token
  }
  return config
})

const loadSeal = async () => {
  try {
    const response = await axios.get('/api/system/seal')
    if (response.data.code === 200 && response.data.data) {
      sealImageUrl.value = response.data.data
    }
  } catch (error) {
    console.error('加载公章失败', error)
  }
}

const handleUploadSuccess = (response) => {
  if (response.code === 200) {
    ElMessage.success('公章上传成功')
    loadSeal()
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

const handleUploadError = () => {
  ElMessage.error('上传失败，请重试')
}

const beforeUpload = (file) => {
  const isImage = file.type === 'image/png' || file.type === 'image/jpeg' || file.type === 'image/jpg'
  const isLt3M = file.size / 1024 / 1024 < 3

  if (!isImage) {
    ElMessage.error('只能上传 PNG 或 JPG 格式的图片!')
  }
  if (!isLt3M) {
    ElMessage.error('图片大小不能超过 3MB!')
  }
  return isImage && isLt3M
}

const deleteSeal = async () => {
  try {
    const response = await axios.delete('/api/system/seal')
    if (response.data.code === 200) {
      ElMessage.success('公章删除成功')
      sealImageUrl.value = ''
    } else {
      ElMessage.error(response.data.message || '删除失败')
    }
  } catch (error) {
    ElMessage.error('删除失败：' + (error.response?.data?.message || error.message))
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
  loadSeal()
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
.card-header h3 { margin: 0; font-size: 18px; color: #1e293b; }

.seal-container {
  display: flex;
  gap: 40px;
  align-items: flex-start;
}

.seal-preview {
  flex: 1;
  text-align: center;
}

.seal-preview h4 {
  margin-bottom: 15px;
  color: #1e293b;
}

.seal-image {
  max-width: 200px;
  max-height: 200px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  padding: 10px;
  background: white;
}

.seal-uploader {
  flex: 1;
}

.upload-area {
  width: 200px;
  height: 200px;
  border: 2px dashed #dcdfe6;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: border-color 0.3s;
}

.upload-area:hover {
  border-color: #409eff;
}

.upload-icon {
  font-size: 48px;
  color: #c0c4cc;
  margin-bottom: 10px;
}

.upload-text {
  font-size: 14px;
  color: #606266;
  margin-bottom: 5px;
}

.upload-hint {
  font-size: 12px;
  color: #909399;
}
</style>
