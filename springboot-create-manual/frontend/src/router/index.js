import { createRouter, createWebHistory } from 'vue-router'

const routes = [
    { path: '/', component: () => import('../views/Login.vue') },
    { path: '/admin', component: () => import('../views/Admin.vue') },
    { path: '/admin/profile/view', component: () => import('../views/ProfileView.vue') },
    { path: '/admin/profile/edit', component: () => import('../views/ProfileView.vue') },
    { path: '/admin/user', component: () => import('../views/User.vue') },
    { path: '/admin/lab-info', component: () => import('../views/LabInfo.vue') },
    { path: '/admin/approve-reservation', component: () => import('../views/ApproveReservation.vue') },
    { path: '/admin/statistics/visualization', component: () => import('../views/DataVisualization.vue') },
    { path: '/admin/statistics/export', component: () => import('../views/DataExport.vue') },
    { path: '/admin/system-management', component: () => import('../views/SystemManagement.vue') },
    { path: '/teacher', component: () => import('../views/Teacher.vue') },
    { path: '/student', component: () => import('../views/Student.vue') }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

export default router
