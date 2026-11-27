export interface AdminOrder { id: number; orderNo: string; fulfillmentType: string; bookingDate: string; bookingStartTime: string; payableAmount: number; paymentStatus: string; orderStatus: string; contactName: string; contactPhone: string }
interface ApiResponse<T> { data: T; code: string; message: string }
export async function fetchOrders(status?: string): Promise<AdminOrder[]> {
  const query = status ? `?status=${encodeURIComponent(status)}` : ''
  const response = await fetch(`/api/admin/v1/orders${query}`)
  if (!response.ok) throw new Error(`订单请求失败（${response.status}）`)
  const result = await response.json() as ApiResponse<AdminOrder[]>
  if (result.code !== 'OK') throw new Error(result.message)
  return result.data
}
