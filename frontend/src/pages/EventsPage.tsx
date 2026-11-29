
import { useEffect, useState } from 'react'
import axios from 'axios'
import {
    Activity,
    AlertCircle,
    ChevronLeft,
    ChevronRight,
    Clock3,
    Copy,
    Search,
    X,
} from 'lucide-react'

import {
    getEvents,
    type EventResponse,
    type EventStatus,
} from '../api/events'

const PAGE_SIZE = 10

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

function StatusBadge({ status }: { status: EventStatus }) {
    const styles: Record<EventStatus, string> = {
        ACCEPTED: 'bg-[#EAF3FB] text-[#014F91]',
        PUBLISHED: 'bg-[#EEF7EE] text-[#2E844A]',
        FAILED: 'bg-[#FEF1EE] text-[#BA0517]',
    }

    const dotStyles: Record<EventStatus, string> = {
        ACCEPTED: 'bg-[#0176D3]',
        PUBLISHED: 'bg-[#2E844A]',
        FAILED: 'bg-[#BA0517]',
    }

    return (
        <span
            className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-[11px] font-semibold ${styles[status]}`}
        >
      <span className={`h-1.5 w-1.5 rounded-full ${dotStyles[status]}`} />
            {status}
    </span>
    )
}

function EventDetails({
                          event,
                          onClose,
                      }: {
    event: EventResponse
    onClose: () => void
}) {
    const [copied, setCopied] = useState(false)


    async function copyPayload() {
        try {
            await navigator.clipboard.writeText(
                JSON.stringify(event.payload, null, 2),
            )
            setCopied(true)
            window.setTimeout(() => setCopied(false), 1500)
        } catch {
            setCopied(false)
        }
    }

    return (
        <div className="fixed inset-0 z-40 flex justify-end bg-black/30">
            <button
                type="button"
                aria-label="Close event details"
                className="absolute inset-0 cursor-default"
                onClick={onClose}
            />

            <aside className="relative z-10 flex h-full w-full max-w-[620px] flex-col border-l border-[#E5E5E5] bg-white shadow-xl">
                <div className="flex items-center justify-between border-b border-[#E5E5E5] px-6 py-5">
                    <div>
                        <h2 className="text-[17px] font-semibold text-[#181818]">
                            Event details
                        </h2>
                        <p className="mt-1 text-[12px] text-[#706E6B]">
                            Inspect event metadata and payload.
                        </p>
                    </div>

                    <button
                        type="button"
                        onClick={onClose}
                        aria-label="Close"
                        className="rounded-lg p-2 text-[#706E6B] hover:bg-[#F3F3F3]"
                    >
                        <X size={19} />
                    </button>
                </div>

                <div className="flex-1 space-y-6 overflow-y-auto p-6">
                    <section>
                        <p className="mb-3 text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                            Event information
                        </p>

                        <div className="space-y-4 rounded-lg border border-[#E5E5E5] p-4">
                            <div>
                                <p className="text-[11px] text-[#706E6B]">Event type</p>
                                <p className="mt-1 text-[13px] font-semibold text-[#181818]">
                                    {event.eventType}
                                </p>
                            </div>

                            <div>
                                <p className="text-[11px] text-[#706E6B]">Event ID</p>
                                <p className="mt-1 break-all font-mono text-[12px] text-[#444444]">
                                    {event.eventId}
                                </p>
                            </div>

                            <div className="flex items-center justify-between gap-3">
                                <div>
                                    <p className="mb-1 text-[11px] text-[#706E6B]">Status</p>
                                    <StatusBadge status={event.status} />
                                </div>

                                <div className="text-right">
                                    <p className="text-[11px] text-[#706E6B]">Created at</p>
                                    <p className="mt-1 text-[12px] text-[#444444]">
                                        {formatDate(event.createdAt)}
                                    </p>
                                </div>
                            </div>
                        </div>
                    </section>

                    <section>
                        <div className="mb-3 flex items-center justify-between">
                            <div>
                                <p className="text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                    Event payload
                                </p>
                                <p className="mt-1 text-[12px] text-[#706E6B]">
                                    Original JSON payload received by EventFlow.
                                </p>
                            </div>

                            <button
                                type="button"
                                onClick={copyPayload}
                                className="inline-flex items-center gap-1.5 rounded-lg border border-[#DDDBDA] px-3 py-2 text-[12px] font-medium text-[#444444] hover:bg-[#F8F9FB]"
                            >
                                <Copy size={14} />
                                {copied ? 'Copied' : 'Copy JSON'}
                            </button>
                        </div>

                        <pre className="max-h-[420px] overflow-auto rounded-lg border border-[#E5E5E5] bg-[#F8F9FB] p-4 font-mono text-[12px] leading-6 text-[#333333]">
              {JSON.stringify(event.payload, null, 2)}
            </pre>
                    </section>
                </div>
            </aside>
        </div>
    )
}

export default function EventsPage() {
    const [events, setEvents] = useState<EventResponse[]>([])
    const [search, setSearch] = useState('')
    const [debouncedSearch, setDebouncedSearch] = useState('')
    const [status, setStatus] = useState<EventStatus | ''>('')
    const [page, setPage] = useState(0)
    const [totalElements, setTotalElements] = useState(0)
    const [totalPages, setTotalPages] = useState(0)
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [selectedEvent, setSelectedEvent] = useState<EventResponse | null>(null)


    useEffect(() => {
        const timer = window.setTimeout(() => {
            setDebouncedSearch(search.trim())
        }, 350)

        return () => window.clearTimeout(timer)
    }, [search])

    useEffect(() => {
        const controller = new AbortController()

        async function loadEvents() {
            setLoading(true)
            setError('')

            try {
                const result = await getEvents(
                    {
                        page,
                        size: PAGE_SIZE,
                        eventType: debouncedSearch || undefined,
                        status: status || undefined,
                    },
                    controller.signal,
                )

                setEvents(result.content)
                setTotalElements(result.totalElements)
                setTotalPages(result.totalPages)
            } catch (err) {
                if (controller.signal.aborted) return

                if (axios.isAxiosError(err)) {
                    setError(
                        err.response?.data?.message ||
                        'Unable to load events. Please check the backend connection.',
                    )
                } else {
                    setError('Something went wrong while loading events.')
                }
            } finally {
                if (!controller.signal.aborted) {
                    setLoading(false)
                }
            }
        }

        loadEvents()

        return () => controller.abort()
    }, [page, debouncedSearch, status])

    function handleSearch(value: string) {
        setSearch(value)
        setPage(0)
    }

    function handleStatusChange(value: string) {
        setStatus(value as EventStatus | '')
        setPage(0)
    }

    const startRecord = totalElements === 0 ? 0 : page * PAGE_SIZE + 1
    const endRecord = Math.min((page + 1) * PAGE_SIZE, totalElements)

    return (
        <div className="space-y-7">
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
                <div>
                    <h1 className="text-[26px] font-semibold leading-8 tracking-[-0.03em] text-[#181818]">
                        Events
                    </h1>
                    <p className="mt-1 text-[13px] leading-5 text-[#444444]">
                        Browse, inspect and monitor events received by your workspace.
                    </p>
                </div>

                <div className="inline-flex items-center gap-2 self-start rounded-lg border border-[#E5E5E5] bg-white px-3 py-2 text-[12px] font-medium text-[#444444]">
                    <Activity size={15} className="text-[#0176D3]" />
                    Live backend data
                </div>
            </div>

            <section className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                <div className="rounded-xl border border-[#E5E5E5] bg-white p-4 shadow-sm">
                    <p className="text-[12px] font-medium text-[#706E6B]">
                        Total matching events
                    </p>
                    <p className="mt-2 text-[25px] font-semibold tabular-nums text-[#181818]">
                        {totalElements.toLocaleString('en-IN')}
                    </p>
                </div>

                <div className="rounded-xl border border-[#E5E5E5] bg-white p-4 shadow-sm">
                    <p className="text-[12px] font-medium text-[#706E6B]">
                        Current page
                    </p>
                    <p className="mt-2 text-[25px] font-semibold tabular-nums text-[#181818]">
                        {totalPages === 0 ? 0 : page + 1}
                        <span className="ml-1 text-[15px] font-medium text-[#706E6B]">
              / {totalPages}
            </span>
                    </p>
                </div>

                <div className="rounded-xl border border-[#E5E5E5] bg-white p-4 shadow-sm">
                    <p className="text-[12px] font-medium text-[#706E6B]">
                        Records per page
                    </p>
                    <p className="mt-2 text-[25px] font-semibold tabular-nums text-[#181818]">
                        {PAGE_SIZE}
                    </p>
                </div>
            </section>

            <section className="overflow-hidden rounded-xl border border-[#E5E5E5] bg-white shadow-sm">
                <div className="flex flex-col gap-4 border-b border-[#E5E5E5] px-5 py-4 lg:flex-row lg:items-center lg:justify-between">
                    <div>
                        <h2 className="text-[15px] font-semibold text-[#181818]">
                            Event activity
                        </h2>
                        <p className="mt-1 text-[12px] text-[#706E6B]">
                            Search and filter your incoming events.
                        </p>
                    </div>

                    <div className="flex flex-col gap-2 sm:flex-row">
                        <div className="relative">
                            <Search
                                size={16}
                                className="absolute left-3 top-1/2 -translate-y-1/2 text-[#706E6B]"
                            />
                            <input
                                type="text"
                                value={search}
                                onChange={(e) => handleSearch(e.target.value)}
                                placeholder="Search event type..."
                                className="h-10 w-full rounded-lg border border-[#DDDBDA] bg-white pl-9 pr-3 text-[12px] text-[#181818] outline-none placeholder:text-[#999999] focus:border-[#0176D3] focus:ring-2 focus:ring-[#0176D3]/10 sm:w-[230px]"
                            />
                        </div>

                        <select
                            value={status}
                            onChange={(e) => handleStatusChange(e.target.value)}
                            className="h-10 rounded-lg border border-[#DDDBDA] bg-white px-3 text-[12px] text-[#444444] outline-none focus:border-[#0176D3] sm:w-[160px]"
                        >
                            <option value="">All statuses</option>
                            <option value="ACCEPTED">Accepted</option>
                            <option value="PUBLISHED">Published</option>
                            <option value="FAILED">Failed</option>
                        </select>
                    </div>
                </div>

                {error && (
                    <div className="m-5 flex items-start gap-3 rounded-lg border border-[#F4C7C3] bg-[#FEF1EE] p-4">
                        <AlertCircle size={18} className="mt-0.5 shrink-0 text-[#BA0517]" />
                        <div>
                            <p className="text-[13px] font-semibold text-[#BA0517]">
                                Could not load events
                            </p>
                            <p className="mt-1 text-[12px] text-[#8E030F]">{error}</p>
                            <button
                                type="button"
                                onClick={() => setPage((current) => current)}
                                className="mt-2 text-[12px] font-semibold text-[#014F91] underline"
                            >
                                Try again
                            </button>
                        </div>
                    </div>
                )}

                <div className="overflow-x-auto">
                    <table className="w-full min-w-[780px] border-collapse text-left">
                        <thead className="bg-[#F8F9FB]">
                        <tr className="border-b border-[#E5E5E5]">
                            <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                Event type
                            </th>
                            <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                Event ID
                            </th>
                            <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                Status
                            </th>
                            <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                Created at
                            </th>
                            <th className="px-5 py-3 text-right text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                Details
                            </th>
                        </tr>
                        </thead>

                        <tbody className="divide-y divide-[#EEEEEE]">
                        {loading ? (
                            Array.from({ length: 5 }).map((_, index) => (
                                <tr key={index}>
                                    {Array.from({ length: 5 }).map((__, cell) => (
                                        <td key={cell} className="px-5 py-5">
                                            <div className="h-3 w-28 animate-pulse rounded bg-[#EEEEEE]" />
                                        </td>
                                    ))}
                                </tr>
                            ))
                        ) : events.length > 0 ? (
                            events.map((event) => (
                                <tr
                                    key={event.eventId}
                                    onClick={() => setSelectedEvent(event)}
                                    onKeyDown={(e) => {
                                        if (e.key === 'Enter' || e.key === ' ') {
                                            e.preventDefault()
                                            setSelectedEvent(event)
                                        }
                                    }}
                                    tabIndex={0}
                                    className="cursor-pointer transition-colors hover:bg-[#F8F9FB] focus:bg-[#F8F9FB] focus:outline-none"
                                >
                                    <td className="whitespace-nowrap px-5 py-4 text-[13px] font-semibold text-[#181818]">
                                        {event.eventType}
                                    </td>
                                    <td className="whitespace-nowrap px-5 py-4 font-mono text-[11px] text-[#706E6B]">
                                        {event.eventId}
                                    </td>
                                    <td className="whitespace-nowrap px-5 py-4">
                                        <StatusBadge status={event.status} />
                                    </td>
                                    <td className="whitespace-nowrap px-5 py-4 text-[12px] text-[#706E6B]">
                      <span className="inline-flex items-center gap-1.5">
                        <Clock3 size={13} />
                          {formatDate(event.createdAt)}
                      </span>
                                    </td>
                                    <td className="whitespace-nowrap px-5 py-4 text-right text-[12px] font-semibold text-[#0176D3]">
                                        View details
                                    </td>
                                </tr>
                            ))
                        ) : (
                            <tr>
                                <td colSpan={5} className="px-5 py-16 text-center">
                                    <div className="mx-auto flex h-11 w-11 items-center justify-center rounded-full bg-[#F3F3F3] text-[#706E6B]">
                                        <Search size={19} />
                                    </div>
                                    <p className="mt-3 text-[13px] font-semibold text-[#181818]">
                                        No events found
                                    </p>
                                    <p className="mt-1 text-[12px] text-[#706E6B]">
                                        Try changing your search or status filter.
                                    </p>
                                </td>
                            </tr>
                        )}
                        </tbody>
                    </table>
                </div>

                <div className="flex flex-col gap-3 border-t border-[#E5E5E5] px-5 py-3 sm:flex-row sm:items-center sm:justify-between">
                    <p className="text-[11px] text-[#706E6B]">
                        Showing {startRecord}–{endRecord} of {totalElements} events
                    </p>

                    <div className="flex items-center gap-2">
                        <button
                            type="button"
                            disabled={page === 0 || loading}
                            onClick={() => setPage((current) => Math.max(0, current - 1))}
                            className="inline-flex items-center gap-1 rounded-lg border border-[#DDDBDA] px-3 py-2 text-[11px] font-medium text-[#444444] hover:bg-[#F8F9FB] disabled:cursor-not-allowed disabled:opacity-40"
                        >
                            <ChevronLeft size={14} />
                            Previous
                        </button>

                        <span className="px-2 text-[11px] tabular-nums text-[#706E6B]">
              Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
            </span>

                        <button
                            type="button"
                            disabled={page + 1 >= totalPages || loading}
                            onClick={() => setPage((current) => current + 1)}
                            className="inline-flex items-center gap-1 rounded-lg border border-[#DDDBDA] px-3 py-2 text-[11px] font-medium text-[#444444] hover:bg-[#F8F9FB] disabled:cursor-not-allowed disabled:opacity-40"
                        >
                            Next
                            <ChevronRight size={14} />
                        </button>
                    </div>
                </div>
            </section>

            {selectedEvent && (
                <EventDetails
                    event={selectedEvent}
                    onClose={() => setSelectedEvent(null)}
                />
            )}
        </div>
    )
}
