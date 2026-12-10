<template>
  <aside class="sidebar">
    <el-menu
        :default-active="activeIndex"
        :router="false"
        background-color="#0284c7"
        text-color="#e0f2fe"
        active-text-color="#ffffff"
    >
      <el-menu-item index="home" @click="$router.push('/admin')">
        <el-icon><HomeFilled /></el-icon>
        <span>系统首页</span>
      </el-menu-item>

      <el-sub-menu index="profile">
        <template #title>
          <el-icon><User /></el-icon>
          <span>个人信息管理</span>
        </template>
        <el-menu-item index="profile-view" @click="$router.push('/admin/profile/view')">个人信息查看</el-menu-item>
        <el-menu-item index="profile-edit" @click="$router.push('/admin/profile/edit')">修改个人信息</el-menu-item>
      </el-sub-menu>

      <el-menu-item index="user" @click="$router.push('/admin/user')">
        <el-icon><User /></el-icon>
        <span>用户信息管理</span>
      </el-menu-item>

      <el-sub-menu index="lab">
        <template #title>
          <el-icon><OfficeBuilding /></el-icon>
          <span>实验室资源管理</span>
        </template>
        <el-menu-item index="lab-info" @click="$router.push('/admin/lab-info')">实验室信息管理</el-menu-item>
        <el-menu-item index="approve-reservation" @click="$router.push('/admin/approve-reservation')">预约申请审批</el-menu-item>
      </el-sub-menu>

      <el-sub-menu index="statistics">
        <template #title>
          <el-icon><DataAnalysis /></el-icon>
          <span>数据统计分析</span>
        </template>
        <el-menu-item index="data-visualization" @click="$router.push('/admin/statistics/visualization')">数据可视化</el-menu-item>
        <el-menu-item index="data-export" @click="$router.push('/admin/statistics/export')">预约数据导出</el-menu-item>
      </el-sub-menu>

      <el-menu-item index="system-management" @click="$router.push('/admin/system-management')">
        <el-icon><Setting /></el-icon>
        <span>系统管理功能</span>
      </el-menu-item>
    </el-menu>
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { HomeFilled, User, OfficeBuilding, DataAnalysis, Setting } from '@element-plus/icons-vue'

const route = useRoute()

const activeIndex = computed(() => {
  const path = route.path
  if (path === '/admin') return 'home'
  if (path.includes('/admin/profile')) return 'profile'
  if (path.includes('/admin/user')) return 'user'
  if (path.includes('/admin/lab-info')) return 'lab-info'
  if (path.includes('/admin/approve-reservation')) return 'approve-reservation'
  if (path.includes('/admin/statistics/visualization')) return 'data-visualization'
  if (path.includes('/admin/statistics/export')) return 'data-export'
  if (path.includes('/admin/system-management')) return 'system-management'
  return 'home'
})
</script>

<style scoped>
.sidebar {
  width: 240px;
  background: #0284c7;
  overflow-y: auto;
  height: 100%;
}
</style>
