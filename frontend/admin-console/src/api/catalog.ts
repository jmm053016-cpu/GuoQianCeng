export interface Category { id: number; name: string; sortNo: number; status: string }
export interface Product { id: number; categoryId: number; categoryName: string; name: string; subtitle?: string; coverUrl?: string; status: string; bookingStatus: string }

interface ApiResponse<T> { data: T; code: string; message: string }

async function get<T>(path: string): Promise<T> {
  const response = await fetch(`/api/admin/v1${path}`)
  if (!response.ok) throw new Error(`请求失败（${response.status}）`)
  const result = await response.json() as ApiResponse<T>
  if (result.code !== 'OK') throw new Error(result.message)
  return result.data
}

export const catalogApi = {
  categories: () => get<Category[]>('/catalog/categories'),
  products: (categoryId?: number) => get<Product[]>(`/catalog/products${categoryId ? `?categoryId=${categoryId}` : ''}`),
}
