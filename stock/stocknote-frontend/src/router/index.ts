import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
  {
    path: '/',
    component: () => import('@/components/AppLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('@/views/DashboardView.vue') },
      { path: 'trades', name: 'trades', component: () => import('@/views/TradeListView.vue') },
      { path: 'positions', name: 'positions', component: () => import('@/views/PositionView.vue') },
      { path: 'trades/new', name: 'trade-new', component: () => import('@/views/TradeFormView.vue') },
      { path: 'trades/:id/edit', name: 'trade-edit', component: () => import('@/views/TradeFormView.vue') },
      { path: 'instruments', name: 'instruments', component: () => import('@/views/InstrumentSearchView.vue') },
      { path: 'instruments/:code', name: 'instrument-detail', component: () => import('@/views/InstrumentDetailView.vue') },
      { path: 'trading-style', name: 'trading-style', component: () => import('@/views/TradingStyleView.vue') },
      { path: 'reviews', name: 'reviews', component: () => import('@/views/ReviewListView.vue') },
      { path: 'reviews/new', name: 'review-new', component: () => import('@/views/ReviewFormView.vue') },
      { path: 'reviews/:id', name: 'review-detail', component: () => import('@/views/ReviewDetailView.vue') },
      { path: 'reviews/:id/edit', name: 'review-edit', component: () => import('@/views/ReviewFormView.vue') },
      { path: 'watchlist', name: 'watchlist', component: () => import('@/views/WatchlistView.vue') },
      { path: 'settings', name: 'settings', component: () => import('@/views/SettingsView.vue') }
    ]
  }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to, _from, next) => {
  const auth = useAuthStore()
  if (to.name !== 'login' && !auth.accessToken) next({ name: 'login' })
  else if (to.name === 'login' && auth.accessToken) next({ name: 'dashboard' })
  else next()
})

export default router
