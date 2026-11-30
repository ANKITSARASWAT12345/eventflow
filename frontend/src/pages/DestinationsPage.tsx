
import { useEffect, useMemo, useState } from 'react'
import axios from 'axios'
import {
    AlertCircle,
    CheckCircle2,
    Globe,
    Loader2,
    Plus,
    RefreshCw,
    Search,
    Webhook,
    XCircle,
} from 'lucide-react'

import {
    getDestinations,
    updateDestinationStatus,
    type DestinationResponse,
} from '../api/destinations'

function formatDate(value: string) {
    return new Intl.DateTimeFormat('en-IN', {
        day: '2-digit',
        month: 'short',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
        hour12: true,
    }).format(new Date(value))
}

function StatusBadge({ enabled }: { enabled: boolean }) {
    return (
        <span
            className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-[11px] font-semibold ${
                enabled
                    ? 'bg-[#EEF7EE] text-[#2E844A]'
                    : 'bg-[#F3F3F3] text-[#706E6B]'
            }`}
        >
            <span
                className={`h-1.5 w-1.5 rounded-full ${
                    enabled ? 'bg-[#2E844A]' : 'bg-[#706E6B]'
                }`}
            />
            {enabled ? 'Enabled' : 'Disabled'}
        </span>
    )
}

export default function DestinationsPage() {
    const [destinations, setDestinations] = useState<DestinationResponse[]>([])
    const [search, setSearch] = useState('')
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [updatingId, setUpdatingId] = useState<string | null>(null)
    const [refreshing, setRefreshing] = useState(false)

    async function loadDestinations(signal?: AbortSignal) {
        try {
            setError('')
            const response = await getDestinations(signal)
            setDestinations(response)
        } catch (err) {
            if (axios.isCancel(err)) return

            setError(
                axios.isAxiosError(err)
                    ? err.response?.data?.message || 'Unable to load destinations.'
                    : 'Something went wrong while loading destinations.',
            )
        } finally {
            if (!signal?.aborted) {
                setLoading(false)
                setRefreshing(false)
            }
        }
    }

    useEffect(() => {
        const controller = new AbortController()
        void loadDestinations(controller.signal)

        return () => controller.abort()
    }, [])

    const filteredDestinations = useMemo(() => {
        const query = search.trim().toLowerCase()

        if (!query) return destinations

        return destinations.filter((destination) =>
            destination.name.toLowerCase().includes(query) ||
            destination.url.toLowerCase().includes(query),
        )
    }, [destinations, search])

    const enabledCount = destinations.filter(
        (destination) => destination.enabled,
    ).length

    async function handleStatusToggle(destination: DestinationResponse) {
        try {
            setUpdatingId(destination.destinationId)
            setError('')

            const updated = await updateDestinationStatus(
                destination.destinationId,
                { enabled: !destination.enabled },
            )

            setDestinations((current) =>
                current.map((item) =>
                    item.destinationId === updated.destinationId
                        ? updated
                        : item,
                ),
            )
        } catch (err) {
            setError(
                axios.isAxiosError(err)
                    ? err.response?.data?.message || 'Unable to update destination status.'
                    : 'Something went wrong while updating destination.',
            )
        } finally {
            setUpdatingId(null)
        }
    }

    function handleRefresh() {
        setRefreshing(true)
        void loadDestinations()
    }

    return (
        <div className="space-y-6">
            {/* Page heading */}
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
                <div>
                    <h1 className="text-2xl font-semibold tracking-tight text-[#181818]">
                        Destinations
                    </h1>
                    <p className="mt-1 text-sm text-[#706E6B]">
                        Manage webhook endpoints and their event subscriptions.
                    </p>
                </div>

                <button
                    type="button"
                    disabled
                    title="Create destination will be available in the next step"
                    className="inline-flex cursor-not-allowed items-center justify-center gap-2 rounded-lg bg-[#0176D3] px-4 py-2.5 text-[13px] font-semibold text-white opacity-70"
                >
                    <Plus size={17} />
                    Add destination
                </button>
            </div>

            {/* Summary cards */}
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                <div className="rounded-xl border border-[#E5E5E5] bg-white p-5">
                    <div className="flex items-center justify-between">
                        <p className="text-[12px] font-medium text-[#706E6B]">
                            Total destinations
                        </p>
                        <Webhook size={18} className="text-[#0176D3]" />
                    </div>
                    <p className="mt-3 text-2xl font-semibold text-[#181818]">
                        {destinations.length}
                    </p>
                </div>

                <div className="rounded-xl border border-[#E5E5E5] bg-white p-5">
                    <div className="flex items-center justify-between">
                        <p className="text-[12px] font-medium text-[#706E6B]">
                            Active destinations
                        </p>
                        <CheckCircle2 size={18} className="text-[#2E844A]" />
                    </div>
                    <p className="mt-3 text-2xl font-semibold text-[#181818]">
                        {enabledCount}
                    </p>
                </div>

                <div className="rounded-xl border border-[#E5E5E5] bg-white p-5">
                    <div className="flex items-center justify-between">
                        <p className="text-[12px] font-medium text-[#706E6B]">
                            Disabled destinations
                        </p>
                        <XCircle size={18} className="text-[#706E6B]" />
                    </div>
                    <p className="mt-3 text-2xl font-semibold text-[#181818]">
                        {destinations.length - enabledCount}
                    </p>
                </div>
            </div>

            {/* Destinations table */}
            <section className="overflow-hidden rounded-xl border border-[#E5E5E5] bg-white">
                <div className="flex flex-col justify-between gap-3 border-b border-[#E5E5E5] px-5 py-4 sm:flex-row sm:items-center">
                    <div>
                        <h2 className="text-[14px] font-semibold text-[#181818]">
                            All destinations
                        </h2>
                        <p className="mt-1 text-[12px] text-[#706E6B]">
                            {destinations.length} configured endpoint{destinations.length !== 1 ? 's' : ''}
                        </p>
                    </div>

                    <div className="flex gap-2">
                        <div className="relative min-w-0 flex-1 sm:w-64">
                            <Search
                                size={16}
                                className="absolute left-3 top-1/2 -translate-y-1/2 text-[#706E6B]"
                            />
                            <input
                                type="text"
                                value={search}
                                onChange={(event) => setSearch(event.target.value)}
                                placeholder="Search destinations..."
                                className="w-full rounded-lg border border-[#DDDBDA] py-2 pl-9 pr-3 text-[12px] text-[#181818] outline-none placeholder:text-[#9A9A9A] focus:border-[#0176D3]"
                            />
                        </div>

                        <button
                            type="button"
                            onClick={handleRefresh}
                            disabled={loading || refreshing}
                            aria-label="Refresh destinations"
                            className="rounded-lg border border-[#DDDBDA] p-2 text-[#444444] hover:bg-[#F8F9FB] disabled:opacity-50"
                        >
                            <RefreshCw
                                size={16}
                                className={refreshing ? 'animate-spin' : ''}
                            />
                        </button>
                    </div>
                </div>

                {error && (
                    <div className="flex items-center gap-2 border-b border-[#F5C6CB] bg-[#FEF1EE] px-5 py-3 text-[12px] text-[#BA0517]">
                        <AlertCircle size={16} />
                        {error}
                    </div>
                )}

                {loading ? (
                    <div className="flex min-h-64 items-center justify-center gap-2 text-[13px] text-[#706E6B]">
                        <Loader2 size={18} className="animate-spin" />
                        Loading destinations...
                    </div>
                ) : filteredDestinations.length === 0 ? (
                    <div className="flex min-h-64 flex-col items-center justify-center px-5 text-center">
                        <div className="mb-3 rounded-full bg-[#F3F6F9] p-4">
                            <Globe size={24} className="text-[#706E6B]" />
                        </div>
                        <h3 className="text-[14px] font-semibold text-[#181818]">
                            {search ? 'No matching destinations' : 'No destinations yet'}
                        </h3>
                        <p className="mt-1 max-w-sm text-[12px] text-[#706E6B]">
                            {search
                                ? 'Try searching with a different name or URL.'
                                : 'Your configured webhook endpoints will appear here.'}
                        </p>
                    </div>
                ) : (
                    <div className="overflow-x-auto">
                        <table className="w-full min-w-[850px] text-left">
                            <thead className="bg-[#F8F9FB]">
                            <tr className="border-b border-[#E5E5E5]">
                                <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-wide text-[#706E6B]">
                                    Destination
                                </th>
                                <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-wide text-[#706E6B]">
                                    Event types
                                </th>
                                <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-wide text-[#706E6B]">
                                    Status
                                </th>
                                <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-wide text-[#706E6B]">
                                    Created
                                </th>
                                <th className="px-5 py-3 text-right text-[11px] font-semibold uppercase tracking-wide text-[#706E6B]">
                                    Action
                                </th>
                            </tr>
                            </thead>

                            <tbody className="divide-y divide-[#EEEEEE]">
                            {filteredDestinations.map((destination) => (
                                <tr
                                    key={destination.destinationId}
                                    className="transition-colors hover:bg-[#FAFBFC]"
                                >
                                    <td className="max-w-[320px] px-5 py-4">
                                        <p className="truncate text-[13px] font-semibold text-[#181818]">
                                            {destination.name}
                                        </p>
                                        <p className="mt-1 truncate text-[11px] text-[#706E6B]">
                                            {destination.url}
                                        </p>
                                        {destination.description && (
                                            <p className="mt-1 truncate text-[11px] text-[#9A9A9A]">
                                                {destination.description}
                                            </p>
                                        )}
                                    </td>

                                    <td className="max-w-[250px] px-5 py-4">
                                        <div className="flex flex-wrap gap-1.5">
                                            {destination.eventTypes.map((eventType) => (
                                                <span
                                                    key={eventType}
                                                    className="rounded-md border border-[#E5E5E5] bg-[#F8F9FB] px-2 py-1 font-mono text-[10px] text-[#444444]"
                                                >
                                                        {eventType}
                                                    </span>
                                            ))}
                                        </div>
                                    </td>

                                    <td className="px-5 py-4">
                                        <StatusBadge enabled={destination.enabled} />
                                    </td>

                                    <td className="whitespace-nowrap px-5 py-4 text-[11px] text-[#706E6B]">
                                        {formatDate(destination.createdAt)}
                                    </td>

                                    <td className="px-5 py-4 text-right">
                                        <button
                                            type="button"
                                            onClick={() => void handleStatusToggle(destination)}
                                            disabled={updatingId === destination.destinationId}
                                            className={`rounded-lg border px-3 py-1.5 text-[11px] font-semibold transition-colors disabled:opacity-50 ${
                                                destination.enabled
                                                    ? 'border-[#DDDBDA] text-[#444444] hover:bg-[#F3F3F3]'
                                                    : 'border-[#0176D3] text-[#014F91] hover:bg-[#EAF3FB]'
                                            }`}
                                        >
                                            {updatingId === destination.destinationId
                                                ? 'Updating...'
                                                : destination.enabled
                                                    ? 'Disable'
                                                    : 'Enable'}
                                        </button>
                                    </td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}

                {!loading && filteredDestinations.length > 0 && (
                    <div className="border-t border-[#E5E5E5] px-5 py-3 text-[11px] text-[#706E6B]">
                        Showing {filteredDestinations.length} of {destinations.length} destinations
                    </div>
                )}
            </section>
        </div>
    )
}
