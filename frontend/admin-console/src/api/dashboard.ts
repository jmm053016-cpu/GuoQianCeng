export interface DashboardSummary { production?: { bookingDate: string; slotCount: number; capacity: number; occupied: number }; todayOrderCount: number; todayRevenue: number; pendingOrderCount: number; monthOrderCount: number; recentOrders: Array<{ orderNo: string; contactName: string; fulfillmentType: string; payableAmount: number; orderStatus: string }> }
export async function fetchDashboardSummary(): Promise<DashboardSummary> {
  const response = await fetch('/api/admin/v1/dashboard/summary')
  const result = await response.json() as { code: string; message: string; data: DashboardSummary }
  if (!response.ok || result.code !== 'OK') throw new Error(result.message || '经营数据加载失败')
  return result.data
}
