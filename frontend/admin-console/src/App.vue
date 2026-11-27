<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Calendar, DataAnalysis, Goods, House, List, Setting, ShoppingBag, User } from '@element-plus/icons-vue'
import { catalogApi, type Category, type Product } from './api/catalog'
import { fetchOrders, type AdminOrder } from './api/orders'

const activeMenu = ref('dashboard')
const catalogTab = ref('all')
const categories = ref<Category[]>([])
const products = ref<Product[]>([])
const catalogLoading = ref(false)
const catalogError = ref('')
const orders = ref<AdminOrder[]>([])
const orderLoading = ref(false)
const orderError = ref('')
const orderTab = ref('ALL')
const menuItems = [
  { key: 'dashboard', label: '经营概览', icon: DataAnalysis },
  { key: 'orders', label: '订单管理', icon: List },
  { key: 'catalog', label: '商品管理', icon: Goods },
  { key: 'reservations', label: '预约档期', icon: Calendar },
  { key: 'shop', label: '门店设置', icon: House },
]
const recentOrders = [
  { id: 'GC20261126001', customer: '林女士', type: '配送', amount: '¥268.00', status: '待确认' },
  { id: 'GC20261126002', customer: '周先生', type: '到店自提', amount: '¥198.00', status: '制作中' },
  { id: 'GC20261126003', customer: '陈女士', type: '配送', amount: '¥328.00', status: '待自提' },
]
const statusType = (status: string) => status === '制作中' ? 'warning' : status === '待自提' ? 'success' : 'primary'
async function loadCatalog() {
  catalogLoading.value = true
  catalogError.value = ''
  try {
    categories.value = await catalogApi.categories()
    products.value = await catalogApi.products()
  } catch (error) {
    catalogError.value = error instanceof Error ? error.message : '商品数据加载失败'
  } finally {
    catalogLoading.value = false
  }
}
onMounted(loadCatalog)
async function loadOrders() {
  orderLoading.value = true
  orderError.value = ''
  try { orders.value = await fetchOrders(orderTab.value === 'ALL' ? undefined : orderTab.value) }
  catch (error) { orderError.value = error instanceof Error ? error.message : '订单数据加载失败' }
  finally { orderLoading.value = false }
}
onMounted(loadOrders)
</script>

<template>
  <el-container class="admin-shell">
    <el-aside width="232px" class="sidebar">
      <div class="brand"><div class="brand-mark"><ShoppingBag /></div><div><strong>果千层</strong><span>蛋糕预订管理</span></div></div>
      <div class="shop-switcher"><span class="shop-label">当前门店</span><strong>果千层蛋糕店</strong></div>
      <el-menu :default-active="activeMenu" class="side-menu" @select="activeMenu = $event">
        <el-menu-item v-for="item in menuItems" :key="item.key" :index="item.key"><el-icon><component :is="item.icon" /></el-icon><span>{{ item.label }}</span></el-menu-item>
      </el-menu>
      <div class="sidebar-footer"><el-menu class="side-menu"><el-menu-item index="settings"><el-icon><Setting /></el-icon><span>系统设置</span></el-menu-item></el-menu></div>
    </el-aside>
    <el-container>
      <el-header class="topbar"><div><h1>{{ menuItems.find((item) => item.key === activeMenu)?.label || '经营概览' }}</h1><p>欢迎回来，今天也要把每一份甜点做好</p></div><div class="topbar-actions"><el-button text><el-icon><User /></el-icon>店长账号</el-button><el-avatar :size="34">店</el-avatar></div></el-header>
      <el-main class="content">
        <template v-if="activeMenu === 'dashboard'">
          <div class="metric-grid">
            <el-card v-for="metric in [{ label: '今日订单', value: '18', note: '较昨日 +12%', class: 'blue' }, { label: '今日营业额', value: '¥4,286', note: '较昨日 +8.6%', class: 'cyan' }, { label: '待处理订单', value: '6', note: '需要及时确认', class: 'orange' }, { label: '本月完成订单', value: '326', note: '累计营业额 ¥68,420', class: 'green' }]" :key="metric.label" class="metric-card">
              <div class="metric-icon" :class="metric.class"><ShoppingBag /></div><div><span>{{ metric.label }}</span><strong>{{ metric.value }}</strong><small>{{ metric.note }}</small></div>
            </el-card>
          </div>
          <div class="content-grid">
            <el-card class="panel-card" shadow="never"><template #header><div class="panel-header"><strong>近期订单</strong><el-button type="primary" link>查看全部</el-button></div></template><el-table :data="recentOrders" size="large"><el-table-column prop="id" label="订单号" min-width="150" /><el-table-column prop="customer" label="顾客" width="90" /><el-table-column prop="type" label="方式" width="100" /><el-table-column prop="amount" label="金额" width="110" /><el-table-column label="状态" width="100"><template #default="scope"><el-tag :type="statusType(scope.row.status)" effect="light">{{ scope.row.status }}</el-tag></template></el-table-column></el-table></el-card>
            <el-card class="panel-card quick-card" shadow="never"><template #header><strong>快捷操作</strong></template><div class="quick-actions"><button @click="activeMenu = 'catalog'"><el-icon><Goods /></el-icon><span>新增商品</span></button><button @click="activeMenu = 'reservations'"><el-icon><Calendar /></el-icon><span>设置档期</span></button><button @click="activeMenu = 'orders'"><el-icon><List /></el-icon><span>处理订单</span></button><button @click="activeMenu = 'shop'"><el-icon><House /></el-icon><span>门店设置</span></button></div></el-card>
          </div>
        </template>
        <template v-else-if="activeMenu === 'orders'">
          <el-card class="panel-card catalog-card" shadow="never">
            <template #header><div class="panel-header"><strong>订单管理</strong><el-button type="primary" plain>导出订单</el-button></div></template>
            <el-tabs v-model="orderTab" @tab-change="loadOrders">
              <el-tab-pane label="全部订单" name="ALL" /><el-tab-pane label="待支付" name="PENDING_PAYMENT" /><el-tab-pane label="待确认" name="PENDING_ACCEPT" /><el-tab-pane label="制作中" name="IN_PRODUCTION" /><el-tab-pane label="待配送/自提" name="READY" /><el-tab-pane label="已完成" name="COMPLETED" />
            </el-tabs>
            <el-alert v-if="orderError" :title="orderError" type="warning" show-icon :closable="false" />
            <el-table v-loading="orderLoading" :data="orders" empty-text="暂无订单，顾客下单后会显示在这里" size="large">
              <el-table-column prop="orderNo" label="订单号" min-width="170" /><el-table-column prop="contactName" label="顾客" width="90" /><el-table-column prop="fulfillmentType" label="履约方式" width="110" /><el-table-column prop="bookingDate" label="预约日期" width="120" /><el-table-column label="金额" width="110"><template #default="scope">¥{{ Number(scope.row.payableAmount || 0).toFixed(2) }}</template></el-table-column><el-table-column label="状态" width="130"><template #default="scope"><el-tag type="primary" effect="light">{{ scope.row.orderStatus }}</el-tag></template></el-table-column><el-table-column label="操作" width="100"><template #default><el-button type="primary" link>查看详情</el-button></template></el-table-column>
            </el-table>
          </el-card>
        </template>
        <template v-else-if="activeMenu === 'catalog'">
          <el-card class="panel-card catalog-card" shadow="never">
            <template #header><div class="panel-header"><strong>商品管理</strong><el-button type="primary">新增商品</el-button></div></template>
            <el-alert v-if="catalogError" :title="catalogError" type="warning" show-icon :closable="false" />
            <el-tabs v-model="catalogTab" class="catalog-tabs">
              <el-tab-pane label="全部商品" name="all" />
              <el-tab-pane v-for="category in categories" :key="category.id" :label="category.name" :name="`category-${category.id}`" />
            </el-tabs>
            <el-table v-loading="catalogLoading" :data="products" empty-text="暂无商品，请先新增蛋糕商品" size="large">
              <el-table-column prop="name" label="商品名称" min-width="180" />
              <el-table-column prop="categoryName" label="分类" width="130" />
              <el-table-column prop="minPrepareMinutes" label="提前准备（分钟）" width="150" />
              <el-table-column label="状态" width="110"><template #default="scope"><el-tag :type="scope.row.status === 'PUBLISHED' ? 'success' : 'info'">{{ scope.row.status === 'PUBLISHED' ? '已上架' : '草稿' }}</el-tag></template></el-table-column>
              <el-table-column label="预订" width="100"><template #default="scope"><el-tag :type="scope.row.bookingStatus === 'AVAILABLE' ? 'success' : 'warning'" effect="plain">{{ scope.row.bookingStatus === 'AVAILABLE' ? '可预订' : '暂停' }}</el-tag></template></el-table-column>
            </el-table>
          </el-card>
        </template>
        <el-card v-else class="placeholder-card" shadow="never"><el-empty :description="`${menuItems.find((item) => item.key === activeMenu)?.label}模块正在接入`" /></el-card>
      </el-main>
    </el-container>
  </el-container>
</template>

<style>
:root { --brand-blue: #2563eb; --page-bg: #f3f6fb; --text-main: #17233c; --text-muted: #8490a5; }
* { box-sizing: border-box; } body { margin: 0; min-width: 1080px; color: var(--text-main); background: var(--page-bg); font-family: Inter, "Microsoft YaHei", sans-serif; }
.admin-shell { min-height: 100vh; }.sidebar { background: #fff; border-right: 1px solid #e8edf5; display: flex; flex-direction: column; }.brand { display: flex; align-items: center; gap: 11px; padding: 25px 24px 21px; }.brand-mark { width: 36px; height: 36px; border-radius: 11px; display: grid; place-items: center; color: #fff; background: var(--brand-blue); }.brand strong, .brand span { display: block; }.brand strong { font-size: 17px; letter-spacing: 1px; }.brand span { color: var(--text-muted); font-size: 11px; margin-top: 3px; }.shop-switcher { margin: 2px 16px 18px; padding: 12px 14px; border-radius: 10px; background: #f4f7fd; }.shop-label { display: block; color: var(--text-muted); font-size: 11px; margin-bottom: 4px; }.shop-switcher strong { font-size: 13px; }.side-menu { border-right: 0; padding: 0 10px; }.side-menu .el-menu-item { height: 46px; margin: 3px 0; border-radius: 9px; color: #65728a; }.side-menu .el-menu-item.is-active { color: var(--brand-blue); background: #edf3ff; font-weight: 600; }.side-menu .el-menu-item:hover { color: var(--brand-blue); background: #f5f8ff; }.sidebar-footer { margin-top: auto; padding-bottom: 15px; }
.topbar { height: 88px; padding: 0 34px; display: flex; align-items: center; justify-content: space-between; background: #fff; border-bottom: 1px solid #e8edf5; }.topbar h1 { margin: 0; font-size: 21px; }.topbar p { margin: 5px 0 0; color: var(--text-muted); font-size: 12px; }.topbar-actions { display: flex; align-items: center; gap: 14px; color: #58657c; }.content { padding: 28px 34px; }.metric-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 18px; }.metric-card { border: 0; border-radius: 12px; }.metric-card :deep(.el-card__body) { display: flex; align-items: center; gap: 15px; padding: 21px 20px; }.metric-icon { width: 42px; height: 42px; display: grid; place-items: center; border-radius: 12px; }.metric-icon.blue { color: #2563eb; background: #eaf1ff; }.metric-icon.cyan { color: #0891b2; background: #e7f9fc; }.metric-icon.orange { color: #ea8a18; background: #fff3df; }.metric-icon.green { color: #16a36b; background: #e7f8f0; }.metric-card span, .metric-card strong, .metric-card small { display: block; }.metric-card span { color: var(--text-muted); font-size: 12px; }.metric-card strong { margin: 6px 0 4px; font-size: 25px; }.metric-card small { color: #6aae8d; font-size: 11px; }.content-grid { display: grid; grid-template-columns: minmax(0, 1.7fr) minmax(280px, 1fr); gap: 18px; margin-top: 20px; }.panel-card { border: 0; border-radius: 12px; }.panel-card :deep(.el-card__header) { padding: 19px 22px; border-bottom: 1px solid #eef1f6; }.panel-card :deep(.el-card__body) { padding: 0 22px 18px; }.panel-header { display: flex; align-items: center; justify-content: space-between; }.quick-card :deep(.el-card__body) { padding: 18px; }.quick-actions { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }.quick-actions button { border: 1px solid #edf0f6; background: #fafcff; border-radius: 10px; padding: 18px 8px; color: #59667c; cursor: pointer; }.quick-actions button:hover { border-color: #cbdafe; color: var(--brand-blue); background: #f3f7ff; }.quick-actions .el-icon { display: block; margin: 0 auto 7px; font-size: 21px; color: var(--brand-blue); }.quick-actions span { font-size: 12px; }.placeholder-card { min-height: 410px; border: 0; border-radius: 12px; }
</style>
