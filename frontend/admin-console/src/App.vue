<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Calendar, DataAnalysis, Goods, House, List, Setting, ShoppingBag, User } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { catalogApi, type Category, type Product } from './api/catalog'
import { fetchOrders, type AdminOrder } from './api/orders'
import { fetchDashboardSummary, type DashboardSummary } from './api/dashboard'
import { fetchShop, updateShop, type ShopSettings } from './api/shop'
import { createReservation, fetchReservations, type ReservationSlot } from './api/reservations'

const activeMenu = ref('dashboard')
const catalogTab = ref('all')
const categories = ref<Category[]>([])
const products = ref<Product[]>([])
const catalogLoading = ref(false)
const catalogError = ref('')
const productDialogVisible = ref(false)
const productSaving = ref(false)
const editingProductId = ref<number | null>(null)
const productForm = ref({ name: '', categoryId: 1, subtitle: '', minPrepareMinutes: 360 })
const shopSettings = ref<ShopSettings>({ id: 1, name: '', phone: '', address: '', announcement: '', pickupEnabled: true, deliveryEnabled: false, status: 'OPEN' })
const shopLoading = ref(false)
const shopSaving = ref(false)
const slots = ref<ReservationSlot[]>([])
const slotsLoading = ref(false)
const slotDialog = ref(false)
const slotSaving = ref(false)
const slotForm = ref({ bookingDate: '', startTime: '', endTime: '', capacity: 1 })

function openSlotDialog() {
  slotForm.value = { bookingDate: '', startTime: '', endTime: '', capacity: 1 }
  slotDialog.value = true
}

async function saveSlot() {
  if (!slotForm.value.bookingDate || !slotForm.value.startTime || !slotForm.value.endTime) {
    ElMessage.warning('请填写日期和起止时间')
    return
  }
  slotSaving.value = true
  try {
    await createReservation(slotForm.value)
    slotDialog.value = false
    ElMessage.success('档期已保存')
    await Promise.all([loadReservations(), loadDashboard()])
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '新增档期失败')
  } finally {
    slotSaving.value = false
  }
}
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
const dashboard = ref<DashboardSummary>({ todayOrderCount: 0, todayRevenue: 0, pendingOrderCount: 0, monthOrderCount: 0, recentOrders: [] })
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
function openProductDialog(product?: Product) {
  editingProductId.value = product?.id ?? null
  productForm.value = { name: product?.name ?? '', categoryId: product?.categoryId ?? categories.value[0]?.id ?? 1, subtitle: product?.subtitle ?? '', minPrepareMinutes: product?.minPrepareMinutes ?? 360 }
  productDialogVisible.value = true
}
async function saveProduct() {
  if (!productForm.value.name.trim()) { ElMessage.warning('请输入商品名称'); return }
  productSaving.value = true
  try {
    if (editingProductId.value) await catalogApi.updateProduct(editingProductId.value, productForm.value)
    else await catalogApi.createProduct(productForm.value)
    ElMessage.success('商品已保存'); productDialogVisible.value = false; await loadCatalog()
  } catch (error) { ElMessage.error(error instanceof Error ? error.message : '保存失败') }
  finally { productSaving.value = false }
}
async function toggleProductStatus(product: Product) {
  const nextStatus = product.status === 'PUBLISHED' ? 'DRAFT' : 'PUBLISHED'
  try { await ElMessageBox.confirm(`确认${nextStatus === 'PUBLISHED' ? '上架' : '下架'}“${product.name}”吗？`, '操作确认'); await catalogApi.updateStatus(product.id, nextStatus); ElMessage.success('状态已更新'); await loadCatalog() }
  catch (error) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error instanceof Error ? error.message : '状态更新失败') }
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
async function loadDashboard() {
  try { dashboard.value = await fetchDashboardSummary() } catch (error) { ElMessage.error(error instanceof Error ? error.message : '经营数据加载失败') }
}
onMounted(loadDashboard)
async function loadShop() { shopLoading.value = true; try { shopSettings.value = await fetchShop() } catch (error) { ElMessage.error(error instanceof Error ? error.message : '门店信息加载失败') } finally { shopLoading.value = false } }
async function saveShop() { shopSaving.value = true; try { await updateShop(shopSettings.value); ElMessage.success('门店设置已保存') } catch (error) { ElMessage.error(error instanceof Error ? error.message : '门店设置保存失败') } finally { shopSaving.value = false } }
async function loadReservations() { slotsLoading.value = true; try { slots.value = await fetchReservations() } catch (error) { ElMessage.error(error instanceof Error ? error.message : '预约档期加载失败') } finally { slotsLoading.value = false } }
onMounted(loadShop); onMounted(loadReservations)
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
          <section class="command-strip">
            <div class="command-copy">
              <span class="eyebrow">{{ dashboard.production?.bookingDate }}</span>
              <h2>今日制作台</h2>
              <template v-if="dashboard.production">
                <p v-if="dashboard.production.slotCount">今日开放 {{ dashboard.production.slotCount }} 个时段</p>
                <p v-else>今日暂无开放档期</p>
                <div v-if="dashboard.production.capacity" class="command-progress">
                  <span><i :style="{ width: (100 * dashboard.production.occupied / dashboard.production.capacity) + '%' }"></i></span>
                  <small>已占用 {{ dashboard.production.occupied }} / {{ dashboard.production.capacity }}</small>
                </div>
              </template>
              <p v-else>等待获取档期数据</p>
            </div>
          </section>
          <div class="metric-grid">
            <el-card v-for="metric in [{ label: '今日订单', value: dashboard.todayOrderCount, note: '来自今日预约订单', class: 'blue' }, { label: '今日营业额', value: `¥${Number(dashboard.todayRevenue).toFixed(2)}`, note: '按已支付金额统计', class: 'cyan' }, { label: '待处理订单', value: dashboard.pendingOrderCount, note: '待支付或待确认', class: 'orange' }, { label: '本月新增订单', value: dashboard.monthOrderCount, note: '按本月创建时间统计', class: 'green' }]" :key="metric.label" class="metric-card">
              <div class="metric-icon" :class="metric.class"><ShoppingBag /></div><div><span>{{ metric.label }}</span><strong>{{ metric.value }}</strong><small>{{ metric.note }}</small></div>
            </el-card>
          </div>
          <div class="section-heading"><div><span class="section-kicker">需要关注</span><h3>今天的订单</h3></div><el-button type="primary" link @click="activeMenu = 'orders'">进入订单管理</el-button></div>
          <div class="content-grid">
            <el-card class="panel-card" shadow="never"><template #header><div class="panel-header"><strong>近期订单</strong><el-button type="primary" link @click="activeMenu = 'orders'">查看全部</el-button></div></template><el-table :data="dashboard.recentOrders" size="large" empty-text="暂无订单"><el-table-column prop="orderNo" label="订单号" min-width="150" /><el-table-column prop="contactName" label="顾客" width="90" /><el-table-column prop="fulfillmentType" label="方式" width="100" /><el-table-column label="金额" width="110"><template #default="scope">¥{{ Number(scope.row.payableAmount || 0).toFixed(2) }}</template></el-table-column><el-table-column label="状态" width="100"><template #default="scope"><el-tag type="primary" effect="light">{{ scope.row.orderStatus }}</el-tag></template></el-table-column></el-table></el-card>
            <el-card class="panel-card quick-card" shadow="never"><template #header><div class="panel-header"><strong>快捷操作</strong><span class="panel-caption">常用工作</span></div></template><div class="quick-actions"><button @click="activeMenu = 'catalog'"><el-icon><Goods /></el-icon><span>新增商品</span><small>维护蛋糕与 SKU</small></button><button @click="activeMenu = 'reservations'"><el-icon><Calendar /></el-icon><span>设置档期</span><small>调整制作容量</small></button><button @click="activeMenu = 'orders'"><el-icon><List /></el-icon><span>处理订单</span><small>确认与安排履约</small></button><button @click="activeMenu = 'shop'"><el-icon><House /></el-icon><span>门店设置</span><small>配送与营业规则</small></button></div></el-card>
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
            <template #header><div class="panel-header"><strong>商品管理</strong><el-button type="primary" @click="openProductDialog()">新增商品</el-button></div></template>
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
              <el-table-column label="操作" width="150"><template #default="scope"><el-button type="primary" link @click="openProductDialog(scope.row)">编辑</el-button><el-button type="primary" link @click="toggleProductStatus(scope.row)">{{ scope.row.status === 'PUBLISHED' ? '下架' : '上架' }}</el-button></template></el-table-column>
            </el-table>
          </el-card>
          <el-dialog v-model="productDialogVisible" :title="editingProductId ? '编辑商品' : '新增商品'" width="520px">
            <el-form label-width="110px"><el-form-item label="商品名称"><el-input v-model="productForm.name" placeholder="例如：草莓奶油蛋糕" /></el-form-item><el-form-item label="商品分类"><el-select v-model="productForm.categoryId" style="width: 100%"><el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" /></el-select></el-form-item><el-form-item label="副标题"><el-input v-model="productForm.subtitle" placeholder="一句话介绍商品" /></el-form-item><el-form-item label="准备时间"><el-input-number v-model="productForm.minPrepareMinutes" :min="30" :step="30" /><span class="form-suffix">分钟</span></el-form-item></el-form>
            <template #footer><el-button @click="productDialogVisible = false">取消</el-button><el-button type="primary" :loading="productSaving" @click="saveProduct">保存</el-button></template>
          </el-dialog>
        </template>
        <template v-else-if="activeMenu === 'reservations'">
          <el-card class="panel-card catalog-card" shadow="never"><template #header><div class="panel-header"><strong>预约档期</strong><el-button type="primary" plain @click="openSlotDialog">新增档期</el-button></div></template><el-alert title="容量列显示已占用名额和该时段总容量" type="info" show-icon :closable="false" /><el-table v-loading="slotsLoading" :data="slots" empty-text="暂无未来档期，请先新增预约时段" size="large"><el-table-column prop="bookingDate" label="日期" width="150" /><el-table-column label="时间段" width="180"><template #default="scope">{{ scope.row.startTime }} - {{ scope.row.endTime }}</template></el-table-column><el-table-column label="容量" width="150"><template #default="scope">{{ scope.row.occupiedCount }} / {{ scope.row.capacity }}</template></el-table-column><el-table-column label="状态" width="110"><template #default="scope"><el-tag :type="scope.row.status === 'OPEN' ? 'success' : 'info'">{{ scope.row.status === 'OPEN' ? '开放' : '关闭' }}</el-tag></template></el-table-column></el-table></el-card>
          <el-dialog v-model="slotDialog" title="新增预约档期" width="440px">
            <el-form label-width="90px" @submit.prevent="saveSlot">
              <el-form-item label="预约日期"><el-date-picker v-model="slotForm.bookingDate" value-format="YYYY-MM-DD" /></el-form-item>
              <el-form-item label="开始时间"><el-input v-model="slotForm.startTime" type="time" /></el-form-item>
              <el-form-item label="结束时间"><el-input v-model="slotForm.endTime" type="time" /></el-form-item>
              <el-form-item label="制作容量"><el-input-number v-model="slotForm.capacity" :min="1" :precision="0" /></el-form-item>
            </el-form>
            <template #footer>
              <el-button @click="slotDialog = false">取消</el-button>
              <el-button type="primary" :loading="slotSaving" @click="saveSlot">保存档期</el-button>
            </template>
          </el-dialog>
        </template>
        <template v-else-if="activeMenu === 'shop'">
          <el-card v-loading="shopLoading" class="panel-card settings-card" shadow="never"><template #header><div class="panel-header"><strong>门店设置</strong><el-button type="primary" :loading="shopSaving" @click="saveShop">保存设置</el-button></div></template><el-form label-width="120px" class="settings-form"><el-divider content-position="left">基础信息</el-divider><el-form-item label="门店名称"><el-input v-model="shopSettings.name" /></el-form-item><el-form-item label="联系电话"><el-input v-model="shopSettings.phone" /></el-form-item><el-form-item label="门店地址"><el-input v-model="shopSettings.address" /></el-form-item><el-form-item label="门店公告"><el-input v-model="shopSettings.announcement" type="textarea" :rows="3" /></el-form-item><el-divider content-position="left">履约方式</el-divider><el-form-item label="到店自提"><el-switch v-model="shopSettings.pickupEnabled" active-text="已开启" /></el-form-item><el-form-item label="配送服务"><el-switch v-model="shopSettings.deliveryEnabled" active-text="已开启" /></el-form-item></el-form></el-card>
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
.command-strip { position: relative; min-height: 218px; overflow: hidden; display: flex; justify-content: space-between; margin-bottom: 28px; padding: 31px 38px; border-radius: 18px; background: linear-gradient(112deg, #14213d 0%, #1d3d78 66%, #285fbd 100%); color: #fff; box-shadow: 0 16px 30px rgba(31,70,131,.16); }
.command-strip::after { content: ''; position: absolute; right: 205px; top: -120px; width: 330px; height: 330px; border: 1px solid rgba(255,255,255,.10); border-radius: 50%; box-shadow: 0 0 0 34px rgba(255,255,255,.025), 0 0 0 68px rgba(255,255,255,.018); }
.command-copy { position: relative; z-index: 1; }.eyebrow, .section-kicker { color: #9fbaf3; font-size: 11px; letter-spacing: .06em; }.command-copy h2 { margin: 12px 0 8px; font-size: 28px; font-weight: 650; letter-spacing: -.03em; }.command-copy p { margin: 0; color: #c7d5ef; font-size: 13px; }.command-progress { display: flex; align-items: center; gap: 12px; margin-top: 27px; }.command-progress span { width: 180px; height: 6px; overflow: hidden; border-radius: 10px; background: rgba(255,255,255,.18); }.command-progress i { display: block; width: 60%; height: 100%; border-radius: inherit; background: #f4bd72; }.command-progress small { color: #c7d5ef; font-size: 11px; }
.command-orbit { position: relative; width: 260px; margin-right: 12px; }.orbit-ring { position: absolute; top: 0; right: 22px; width: 190px; height: 190px; border: 1px solid rgba(255,255,255,.2); border-radius: 50%; transform: rotate(-20deg) skewX(-8deg); }.orbit-ring::before, .orbit-ring::after { content: ''; position: absolute; border-radius: 50%; background: #f4bd72; }.orbit-ring::before { top: 22px; left: 21px; width: 8px; height: 8px; }.orbit-ring::after { right: 12px; bottom: 32px; width: 5px; height: 5px; background: #9fbaf3; }.orbit-cake { position: absolute; top: 57px; right: 86px; width: 61px; height: 61px; display: grid; place-items: center; border-radius: 20px; color: #14213d; background: #fff3dc; box-shadow: 0 10px 24px rgba(0,0,0,.18); font-size: 29px; }.orbit-note { position: absolute; z-index: 2; padding: 7px 11px; border: 1px solid rgba(255,255,255,.14); border-radius: 8px; background: rgba(255,255,255,.10); color: #c7d5ef; font-size: 11px; backdrop-filter: blur(8px); }.orbit-note b { display: inline-block; margin-left: 5px; color: #fff; font-size: 14px; }.note-one { top: 20px; right: 0; }.note-two { right: 1px; bottom: 24px; }
.section-heading { display: flex; align-items: end; justify-content: space-between; margin-bottom: 13px; }.section-heading h3 { margin: 5px 0 0; font-size: 17px; letter-spacing: -.02em; }.section-heading .section-kicker { color: #7391c7; }.panel-caption { color: #a0aabd; font-size: 11px; }.quick-actions button { display: grid; grid-template-columns: 34px 1fr; grid-template-rows: 20px 17px; column-gap: 9px; align-items: center; text-align: left; padding: 14px 12px; }.quick-actions .el-icon { grid-row: 1 / 3; margin: 0; }.quick-actions span { font-size: 12px; }.quick-actions small { color: #a0aabd; font-size: 10px; }
.metric-card { transition: transform .18s ease, box-shadow .18s ease; }.metric-card:hover { transform: translateY(-2px); box-shadow: 0 10px 22px rgba(43,76,130,.08); }.panel-card { box-shadow: 0 3px 16px rgba(43,76,130,.045); }.panel-card :deep(.el-table th.el-table__cell) { color: #8c98aa; font-size: 11px; font-weight: 600; background: #fbfcff; }.panel-card :deep(.el-table td.el-table__cell) { color: #3c4b63; font-size: 12px; }.el-button--primary { --el-button-bg-color: var(--brand-blue); --el-button-border-color: var(--brand-blue); --el-button-hover-bg-color: #3475ed; --el-button-hover-border-color: #3475ed; }.form-suffix { margin-left: 9px; color: #8490a5; font-size: 12px; }</style>

