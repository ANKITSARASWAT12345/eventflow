
import {
    Activity,
    ArrowDownRight,
    ArrowUpRight,
    CheckCircle2,
    Clock3,
    Download,
    MoreHorizontal,
    XCircle,
} from 'lucide-react';

const stats = [
    {
        title: 'Events received',
        value: '12,840',
        change: '+12.8%',
        trend: 'up',
        positive: true,
        icon: Activity,
    },
    {
        title: 'Successful deliveries',
        value: '11,920',
        change: '+8.2%',
        trend: 'up',
        positive: true,
        icon: CheckCircle2,
    },
    {
        title: 'Failed deliveries',
        value: '124',
        change: '-3.4%',
        trend: 'down',
        positive: true,
        icon: XCircle,
    },
    {
        title: 'Avg. response time',
        value: '184 ms',
        change: '-12 ms',
        trend: 'down',
        positive: true,
        icon: Clock3,
    },
] as const;

const events = [
    {
        id: 'evt_8f29a1',
        type: 'order.created',
        destination: 'Production API',
        status: 'Delivered',
        time: '2 min ago',
    },
    {
        id: 'evt_7b12c4',
        type: 'payment.completed',
        destination: 'Payment Service',
        status: 'Delivered',
        time: '5 min ago',
    },
    {
        id: 'evt_6a91d2',
        type: 'user.updated',
        destination: 'CRM Integration',
        status: 'Failed',
        time: '12 min ago',
    },
    {
        id: 'evt_5c38e7',
        type: 'order.shipped',
        destination: 'Production API',
        status: 'Delivered',
        time: '18 min ago',
    },
];

export default function OverviewPage() {
    return (
        <div className="space-y-7">

            {/* Page heading */}
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">

                <div>
                    <h1 className="text-[26px] font-semibold leading-8 tracking-[-0.03em] text-[#181818]">
                        Overview
                    </h1>

                    <p className="mt-1 text-[13px] leading-5 text-[#444444]">
                        Monitor your event infrastructure and delivery activity.
                    </p>
                </div>

                <button
                    type="button"
                    className="inline-flex items-center justify-center gap-2 rounded-lg bg-[#0176D3] px-4 py-2.5 text-[13px] font-semibold text-white shadow-sm transition-colors hover:bg-[#014F91] focus:outline-none focus:ring-2 focus:ring-[#0176D3] focus:ring-offset-2"
                >
                    <Download size={16} />
                    Export report
                </button>

            </div>

            {/* Demo data notice */}
            <div className="flex items-start gap-2.5 rounded-lg border border-[#F0D98A] bg-[#FFF9E8] px-4 py-3">

                <Activity size={17} className="mt-0.5 shrink-0 text-[#946B00]" />

                <p className="text-[12px] leading-5 text-[#705500]">
                    <span className="font-semibold">Demo environment:</span>{' '}
                    The metrics and events below are sample data. Live statistics will
                    appear after backend integration.
                </p>

            </div>

            {/* Statistics */}
            <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">

                {stats.map(({ title, value, change, trend, positive, icon: Icon }) => {
                    const TrendIcon = trend === 'up' ? ArrowUpRight : ArrowDownRight;

                    return (
                        <div
                            key={title}
                            className="rounded-xl border border-[#E5E5E5] bg-white p-5 shadow-sm transition-shadow hover:shadow-md"
                        >

                            <div className="flex items-center justify-between gap-2">

                                <p className="text-[13px] font-medium text-[#444444]">
                                    {title}
                                </p>

                                <Icon
                                    size={19}
                                    strokeWidth={1.8}
                                    className="shrink-0 text-[#706E6B]"
                                />

                            </div>

                            <div className="mt-5 flex flex-wrap items-end justify-between gap-2">

                                <h2 className="text-[26px] font-semibold leading-8 tracking-[-0.03em] tabular-nums text-[#181818]">
                                    {value}
                                </h2>

                                <span
                                    className={`inline-flex items-center gap-1 pb-1 text-[11px] font-semibold ${
                                        positive ? 'text-[#2E844A]' : 'text-[#BA0517]'
                                    }`}
                                >
                  <TrendIcon size={14} strokeWidth={2} />
                                    {change}
                </span>

                            </div>

                        </div>
                    );
                })}

            </section>

            {/* Recent events */}
            <section className="overflow-hidden rounded-xl border border-[#E5E5E5] bg-white shadow-sm">

                {/* Section heading */}
                <div className="flex items-center justify-between border-b border-[#E5E5E5] px-5 py-4">

                    <div>
                        <h2 className="text-[15px] font-semibold tracking-[-0.01em] text-[#181818]">
                            Recent events
                        </h2>

                        <p className="mt-1 text-[12px] text-[#706E6B]">
                            Latest event activity across your workspace.
                        </p>
                    </div>

                    <button
                        type="button"
                        aria-label="More event options"
                        className="rounded-lg p-2 text-[#706E6B] transition-colors hover:bg-[#F3F3F3]"
                    >
                        <MoreHorizontal size={20} />
                    </button>

                </div>

                {/* Events table */}
                <div className="overflow-x-auto">

                    <table className="w-full min-w-[760px] border-collapse text-left">

                        <thead className="bg-[#F8F9FB]">

                        <tr className="border-b border-[#E5E5E5]">

                            <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                Event ID
                            </th>

                            <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                Event type
                            </th>

                            <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                Destination
                            </th>

                            <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                Status
                            </th>

                            <th className="px-5 py-3 text-[11px] font-semibold uppercase tracking-[0.07em] text-[#706E6B]">
                                Time
                            </th>

                        </tr>

                        </thead>

                        <tbody className="divide-y divide-[#EEEEEE]">

                        {events.map((event) => (

                            <tr
                                key={event.id}
                                className="transition-colors hover:bg-[#F8F9FB]"
                            >

                                <td className="whitespace-nowrap px-5 py-4 font-mono text-[12px] text-[#706E6B]">
                                    {event.id}
                                </td>

                                <td className="whitespace-nowrap px-5 py-4 text-[13px] font-semibold text-[#181818]">
                                    {event.type}
                                </td>

                                <td className="whitespace-nowrap px-5 py-4 text-[13px] text-[#444444]">
                                    {event.destination}
                                </td>

                                <td className="whitespace-nowrap px-5 py-4">

                    <span
                        className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-[11px] font-semibold ${
                            event.status === 'Delivered'
                                ? 'bg-[#EEF7EE] text-[#2E844A]'
                                : 'bg-[#FEF1EE] text-[#BA0517]'
                        }`}
                    >

                      <span
                          className={`h-1.5 w-1.5 rounded-full ${
                              event.status === 'Delivered'
                                  ? 'bg-[#2E844A]'
                                  : 'bg-[#BA0517]'
                          }`}
                      />

                        {event.status}

                    </span>

                                </td>

                                <td className="whitespace-nowrap px-5 py-4 text-[12px] text-[#706E6B]">
                                    {event.time}
                                </td>

                            </tr>

                        ))}

                        </tbody>

                    </table>

                </div>

                {/* Table footer */}
                <div className="flex items-center justify-between border-t border-[#E5E5E5] px-5 py-3">

                    <p className="text-[11px] text-[#706E6B]">
                        Showing 4 sample events
                    </p>

                    <span className="text-[11px] font-medium text-[#0176D3]">
            Demo data
          </span>

                </div>

            </section>

        </div>
    );
}
