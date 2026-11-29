
import { NavLink, Outlet } from 'react-router-dom';

import {
    Activity,
    Bell,
    ChevronDown,
    CircleHelp,
    LayoutDashboard,
    Settings,
    Webhook,
    Zap,
    Radio,
    Send,
} from 'lucide-react';

const navigation = [
    {
        label: 'Overview',
        path: '/',
        icon: LayoutDashboard,
    },
    {
        label: 'Events',
        path: '/events',
        icon: Zap,
    },
    {
        label: 'Destinations',
        path: '/destinations',
        icon: Webhook,
    },
    {
        label: 'Deliveries',
        path: '/deliveries',
        icon: Send,
    },
];

export default function DashboardLayout() {
    return (
        <div className="min-h-screen bg-[#F8F9FB] text-[#181818]">

            {/* Sidebar */}
            <aside className="fixed inset-y-0 left-0 z-20 hidden w-64 flex-col border-r border-[#E5E5E5] bg-white lg:flex">

                {/* Brand */}
                <div className="flex h-[66px] shrink-0 items-center gap-3 border-b border-[#E5E5E5] px-6">

                    <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[#0176D3] text-white">
                        <Activity size={20} strokeWidth={2.2} />
                    </div>

                    <span className="text-[17px] font-semibold tracking-[-0.02em] text-[#181818]">
            EventFlow
          </span>

                </div>

                {/* Sidebar navigation */}
                <div className="flex-1 overflow-y-auto px-4 py-6">

                    {/* Workspace */}
                    <p className="mb-3 px-2 text-[11px] font-semibold uppercase tracking-[0.08em] text-[#706E6B]">
                        Workspace
                    </p>

                    <button
                        type="button"
                        className="mb-8 flex w-full items-center justify-between rounded-lg border border-[#DDDBDA] bg-white px-3 py-2.5 text-left text-[13px] font-semibold text-[#181818] transition-colors hover:bg-[#F3F3F3]"
                    >
                        <span>My Workspace</span>
                        <ChevronDown size={16} className="text-[#706E6B]" />
                    </button>

                    {/* Platform navigation */}
                    <p className="mb-3 px-2 text-[11px] font-semibold uppercase tracking-[0.08em] text-[#706E6B]">
                        Platform
                    </p>

                    <nav className="space-y-1">

                        {navigation.map(({ label, path, icon: Icon }) => (
                            <NavLink
                                key={path}
                                to={path}
                                end={path === '/'}
                                className={({ isActive }) =>
                                    `flex items-center gap-3 rounded-lg px-3 py-2.5 text-[13px] font-medium transition-colors duration-150 ${
                                        isActive
                                            ? 'bg-[#EAF3FB] text-[#014F91]'
                                            : 'text-[#444444] hover:bg-[#F3F3F3] hover:text-[#181818]'
                                    }`
                                }
                            >
                                <Icon size={18} strokeWidth={1.9} />
                                {label}
                            </NavLink>
                        ))}

                    </nav>
                </div>

                {/* Sidebar footer */}
                <div className="shrink-0 border-t border-[#E5E5E5] p-4">

                    <NavLink
                        to="/settings"
                        className={({ isActive }) =>
                            `flex items-center gap-3 rounded-lg px-3 py-2.5 text-[13px] font-medium transition-colors ${
                                isActive
                                    ? 'bg-[#EAF3FB] text-[#014F91]'
                                    : 'text-[#444444] hover:bg-[#F3F3F3]'
                            }`
                        }
                    >
                        <Settings size={18} strokeWidth={1.9} />
                        Settings
                    </NavLink>

                    <button
                        type="button"
                        className="mt-1 flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-[13px] font-medium text-[#444444] transition-colors hover:bg-[#F3F3F3] hover:text-[#181818]"
                    >
                        <CircleHelp size={18} strokeWidth={1.9} />
                        Help & Support
                    </button>

                </div>
            </aside>

            {/* Main application */}
            <div className="lg:pl-64">

                {/* Header */}
                <header className="sticky top-0 z-10 flex h-[66px] items-center justify-between border-b border-[#E5E5E5] bg-white px-5 sm:px-8">

                    <div className="flex items-center gap-2.5 text-[13px] font-medium text-[#444444]">
                        <Radio size={17} strokeWidth={1.8} className="text-[#706E6B]" />
                        Developer Console
                    </div>

                    <div className="flex items-center gap-4">

                        <button
                            type="button"
                            aria-label="Notifications"
                            className="relative rounded-lg p-2 text-[#706E6B] transition-colors hover:bg-[#F3F3F3] hover:text-[#181818]"
                        >
                            <Bell size={19} strokeWidth={1.8} />
                        </button>

                        <div className="h-7 w-px bg-[#E5E5E5]" />

                        <button
                            type="button"
                            className="flex items-center gap-2.5 rounded-lg py-1 pl-1 pr-2 transition-colors hover:bg-[#F8F9FB]"
                        >
                            <div className="flex h-8 w-8 items-center justify-center rounded-full bg-[#EAF3FB] text-[13px] font-semibold text-[#014F91]">
                                A
                            </div>

                            <span className="hidden text-[13px] font-semibold text-[#181818] sm:block">
                Account
              </span>
                        </button>

                    </div>
                </header>

                {/* Page content */}
                <main className="mx-auto min-h-[calc(100vh-66px)] max-w-[1600px] px-5 py-7 sm:px-8 sm:py-8">
                    <Outlet />
                </main>

            </div>
        </div>
    );
}
