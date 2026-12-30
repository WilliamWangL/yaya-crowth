import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { hasPerm, isLoggedIn } from './store'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('./views/LoginView.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: () => import('./layouts/AdminLayout.vue'),
    children: [
      {
        path: '',
        name: 'dashboard',
        component: () => import('./views/DashboardView.vue'),
        meta: { title: '数据概览', group: '工作台', perm: 'dashboard' }
      },
      {
        path: 'recipes',
        name: 'recipes',
        component: () => import('./views/RecipesView.vue'),
        meta: { title: '食谱审核', group: '内容运营', perm: 'recipes' }
      },
      {
        path: 'products',
        name: 'products',
        component: () => import('./views/ProductsView.vue'),
        meta: { title: '商品管理', group: '商品与联盟', perm: 'products' }
      },
      {
        path: 'orders',
        name: 'orders',
        component: () => import('./views/OrdersView.vue'),
        meta: { title: '联盟订单与返利', group: '商品与联盟', perm: 'orders' }
      },
      {
        path: 'withdrawals',
        name: 'withdrawals',
        component: () => import('./views/WithdrawalsView.vue'),
        meta: { title: '提现审核', group: '商品与联盟', perm: 'withdrawals' }
      },
      {
        path: 'standards',
        name: 'standards',
        component: () => import('./views/StandardsView.vue'),
        meta: { title: '标准与配置', group: '系统', perm: 'standards' }
      },
      {
        path: 'audit',
        name: 'audit',
        component: () => import('./views/AuditView.vue'),
        meta: { title: '审计日志', group: '系统', perm: 'audit' }
      },
      {
        path: 'admins',
        name: 'admins',
        component: () => import('./views/AdminsView.vue'),
        meta: { title: '账号管理', group: '系统', perm: 'admins' }
      },
      {
        path: 'roles',
        name: 'roles',
        component: () => import('./views/RolesView.vue'),
        meta: { title: '角色权限', group: '系统', perm: 'roles' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  document.title = `${to.meta.title || ''} · 芽芽成长运营后台`
  if (!to.meta.public && !isLoggedIn()) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.name === 'login' && isLoggedIn()) {
    return { name: 'dashboard' }
  }
  if (to.meta.perm && !hasPerm(to.meta.perm)) {
    const fallback = ['dashboard', 'recipes', 'products', 'orders', 'withdrawals', 'standards', 'audit', 'admins', 'roles']
      .find((name) => hasPerm(name)) || 'dashboard'
    if (to.name === fallback) return true
    ElMessage.warning('当前角色无该模块权限')
    return { name: fallback }
  }
  return true
})

export default router
