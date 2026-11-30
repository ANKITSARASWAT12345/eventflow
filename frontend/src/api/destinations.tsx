
import axios from 'axios'

export interface DestinationResponse {
    destinationId: string
    name: string
    url: string
    description: string | null
    enabled: boolean
    eventTypes: string[]
    createdAt: string
    updatedAt: string
}

export interface CreateDestinationRequest {
    name: string
    url: string
    description?: string
    eventTypes: string[]
}

export interface UpdateDestinationRequest {
    name: string
    url: string
    description?: string
    eventTypes: string[]
}

export interface UpdateDestinationStatusRequest {
    enabled: boolean
}

const api = axios.create({
    baseURL: '/api/v1',
    headers: {
        'Content-Type': 'application/json',
    },
})

export async function getDestinations(
    signal?: AbortSignal,
): Promise<DestinationResponse[]> {
    const response = await api.get<DestinationResponse[]>(
        '/destinations',
        { signal },
    )

    return response.data
}

export async function getDestinationById(
    destinationId: string,
): Promise<DestinationResponse> {
    const response = await api.get<DestinationResponse>(
        `/destinations/${destinationId}`,
    )

    return response.data
}

export async function createDestination(
    request: CreateDestinationRequest,
): Promise<DestinationResponse> {
    const response = await api.post<DestinationResponse>(
        '/destinations',
        request,
    )

    return response.data
}

export async function updateDestination(
    destinationId: string,
    request: UpdateDestinationRequest,
): Promise<DestinationResponse> {
    const response = await api.put<DestinationResponse>(
        `/destinations/${destinationId}`,
        request,
    )

    return response.data
}

export async function updateDestinationStatus(
    destinationId: string,
    request: UpdateDestinationStatusRequest,
): Promise<DestinationResponse> {
    const response = await api.patch<DestinationResponse>(
        `/destinations/${destinationId}/status`,
        request,
    )

    return response.data
}
