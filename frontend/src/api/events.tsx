
import axios from 'axios'

export type EventStatus = 'ACCEPTED' | 'PUBLISHED' | 'FAILED'

export interface EventResponse {
    eventId: string
    eventType: string
    payload: unknown
    status: EventStatus
    createdAt: string
}

export interface EventPageResponse {
    content: EventResponse[]
    page: number
    size: number
    totalElements: number
    totalPages: number
}

export interface EventFilters {
    page: number
    size: number
    eventType?: string
    status?: EventStatus
}

const api = axios.create({
    baseURL: '/api/v1',
    headers: {
        'Content-Type': 'application/json',
    },
})

export async function getEvents(
    filters: EventFilters,
    signal?: AbortSignal,
): Promise<EventPageResponse> {
    const response = await api.get<EventPageResponse>('/events', {
        params: {
            page: filters.page,
            size: filters.size,
            eventType: filters.eventType || undefined,
            status: filters.status || undefined,
        },
        signal,
    })

    return response.data
}
