export interface ReservationSlot { id: number; bookingDate: string; startTime: string; endTime: string; capacity: number; occupiedCount: number; status: string }
export async function fetchReservations(): Promise<ReservationSlot[]> { const response = await fetch('/api/admin/v1/reservations'); const result = await response.json() as { code: string; message: string; data: ReservationSlot[] }; if (!response.ok || result.code !== 'OK') throw new Error(result.message); return result.data }

export async function createReservation(slot: Pick<ReservationSlot, 'bookingDate' | 'startTime' | 'endTime' | 'capacity'>) {
  const response = await fetch('/api/admin/v1/reservation/slots', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(slot),
  })
  const result = await response.json()
  if (!response.ok || result.code !== 'OK') throw new Error(result.message || '新增档期失败')
}
