
<!-- frontend/src/views/Login.vue -->
<template>
  <div class="login-container">
    <div class="login-box">
      <h2 class="login-title">欢迎登录实验室预约系统</h2>
      <el-form :model="loginForm" :rules="rules" ref="loginFormRef" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="loginForm.username" placeholder="请输入账号" prefix-icon="User" clearable></el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="loginForm.password" placeholder="请输入密码" prefix-icon="Lock" show-password></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleLogin" :loading="loading" class="login-btn">登 录</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import { useRouter } from 'vue-router'

const router = useRouter()
const loginFormRef = ref(null)
const loading = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = () => {
  loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const response = await axios.post('/api/auth/login', loginForm)
        if (response.data.code === 200) {
          const data = response.data.data
          localStorage.setItem('token', data.token)
          localStorage.setItem('role', data.role)
          localStorage.setItem('userId', data.userId)
          localStorage.setItem('name', data.name)
          localStorage.setItem('userInfo', JSON.stringify(data))
          ElMessage.success('登录成功')
          if (data.role === 'ADMIN') router.push('/admin')
          else if (data.role === 'TEACHER') router.push('/teacher')
          else router.push('/student')
        } else {
          ElMessage.error(response.data.message || '登录失败')
        }
      } catch (error) {
        ElMessage.error('登录失败：' + error.message)
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background: url('/bg.jpg') no-repeat center center;
  background-size: cover;
  position: relative;
  overflow: hidden;
}

.login-container::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 82, 217, 0.4);
  z-index: 0;
}

.login-box {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  padding: 50px 45px;
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
  width: 450px;
  position: relative;
  z-index: 1;
}

.login-title {
  text-align: center;
  margin-bottom: 35px;
  color: #0052d9;
  font-size: 24px;
  font-weight: 600;
}

.login-form {
  margin-top: 15px;
}

.login-btn {
  width: 100%;
  height: 45px;
  font-size: 16px;
  background: linear-gradient(135deg, #1e90ff 0%, #0052d9 100%);
  border: none;
}

.login-btn:hover {
  background: linear-gradient(135deg, #3ba3ff 0%, #1e90ff 100%);
}
</style>