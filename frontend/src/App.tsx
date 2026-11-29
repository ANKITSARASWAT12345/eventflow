
import { Navigate, Route, Routes } from 'react-router-dom'
import DashboardLayout from './layouts/DashboardLayout'
import OverviewPage from './pages/OverviewPage'
import EventsPage from './pages/EventsPage'

function PlaceholderPage({ title }: { title: string }) {
    return (
        <div>
            <h1 className="text-2xl font-semibold">{title}</h1>
            <p className="mt-2 text-sm text-slate-500">
                This section will be implemented in the upcoming development phase.
            </p>
        </div>
    )
}

function App() {
    return (
        <Routes>
            <Route element={<DashboardLayout />}>
                <Route path="/" element={<OverviewPage />} />
                <Route path="/events" element={<EventsPage />} />
                <Route
                    path="/destinations"
                    element={<PlaceholderPage title="Destinations" />}
                />
                <Route
                    path="/deliveries"
                    element={<PlaceholderPage title="Deliveries" />}
                />
                <Route
                    path="/settings"
                    element={<PlaceholderPage title="Settings" />}
                />
                <Route path="*" element={<Navigate to="/" replace />} />
            </Route>
        </Routes>
    )
}

export default App
