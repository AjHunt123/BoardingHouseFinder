import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { AppLayout } from '../layouts/AppLayout';
import { AuthLayout } from '../layouts/AuthLayout';
import { AdminHome } from '../pages/AdminHome';
import { ComparePage } from '../pages/ComparePage';
import { LandlordHome } from '../pages/LandlordHome';
import { ListingDetailPage } from '../pages/ListingDetailPage';
import { LoginPage } from '../pages/LoginPage';
import { MyReservationsPage } from '../pages/MyReservationsPage';
import { NotFoundPage } from '../pages/NotFoundPage';
import { NotificationsPage } from '../pages/NotificationsPage';
import { RegisterPage } from '../pages/RegisterPage';
import { SavedPage } from '../pages/SavedPage';
import { StudentHome } from '../pages/StudentHome';
import { homePathFor } from '../utils/roles';
import { RequireAuth } from './RequireAuth';
import { RequireRole } from './RequireRole';

function HomeRedirect() {
  const { user } = useAuth();
  return <Navigate to={user ? homePathFor(user.role) : '/login'} replace />;
}

export function AppRoutes() {
  return (
    <Routes>
      <Route element={<AuthLayout />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
      </Route>

      <Route element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          <Route path="/" element={<HomeRedirect />} />
          <Route path="/notifications" element={<NotificationsPage />} />
          <Route path="/student" element={<RequireRole role="STUDENT"><StudentHome /></RequireRole>} />
          <Route path="/student/listings/:id" element={<RequireRole role="STUDENT"><ListingDetailPage /></RequireRole>} />
          <Route path="/student/reservations" element={<RequireRole role="STUDENT"><MyReservationsPage /></RequireRole>} />
          <Route path="/student/saved" element={<RequireRole role="STUDENT"><SavedPage /></RequireRole>} />
          <Route path="/student/compare" element={<RequireRole role="STUDENT"><ComparePage /></RequireRole>} />
          <Route path="/landlord" element={<RequireRole role="LANDLORD"><LandlordHome /></RequireRole>} />
          <Route path="/admin" element={<RequireRole role="ADMIN"><AdminHome /></RequireRole>} />
        </Route>
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
