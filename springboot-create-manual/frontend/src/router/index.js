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

/**
 * 路由守卫：没登录（localStorage 无 token）一律回登录页。
 *
 * 原来没有任何守卫，直接在地址栏输入 /student 就能进页面，
 * 页面里的接口调用全部 401——用户看到的只是「数据为空 / 调用失败」，很难定位。
 */
router.beforeEach((to, from, next) => {
    if (to.path === '/') {
        next()
        return
    }
    if (!localStorage.getItem('token')) {
        next('/')
        return
    }
    next()
})

export default router
