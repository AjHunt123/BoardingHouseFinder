import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { AppLayout } from '../layouts/AppLayout';
import { AuthLayout } from '../layouts/AuthLayout';
import { AdminHome } from '../pages/AdminHome';
import { AdminLandlordsPage } from '../pages/admin/AdminLandlordsPage';
import { ProfilePage } from '../pages/ProfilePage';
import { AdminActivityPage } from '../pages/admin/AdminActivityPage';
import { AdminListingsPage } from '../pages/admin/AdminListingsPage';
import { AdminReportsPage } from '../pages/admin/AdminReportsPage';
import { AdminReservationsPage } from '../pages/admin/AdminReservationsPage';
import { AdminUsersPage } from '../pages/admin/AdminUsersPage';
import { ComparePage } from '../pages/ComparePage';
import { LandlordHome } from '../pages/LandlordHome';
import { LandlordReservationsPage } from '../pages/landlord/LandlordReservationsPage';
import { ListingFormPage } from '../pages/landlord/ListingFormPage';
import { MyListingsPage } from '../pages/landlord/MyListingsPage';
import { VerificationPage } from '../pages/landlord/VerificationPage';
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
          <Route path="/landlord/listings" element={<RequireRole role="LANDLORD"><MyListingsPage /></RequireRole>} />
          <Route path="/landlord/listings/new" element={<RequireRole role="LANDLORD"><ListingFormPage /></RequireRole>} />
          <Route path="/landlord/listings/:id" element={<RequireRole role="LANDLORD"><ListingFormPage /></RequireRole>} />
          <Route path="/landlord/reservations" element={<RequireRole role="LANDLORD"><LandlordReservationsPage /></RequireRole>} />
          <Route path="/landlord/verification" element={<RequireRole role="LANDLORD"><VerificationPage /></RequireRole>} />
          <Route path="/admin" element={<RequireRole role="ADMIN"><AdminHome /></RequireRole>} />
          <Route path="/admin/listings" element={<RequireRole role="ADMIN"><AdminListingsPage /></RequireRole>} />
          <Route path="/admin/landlords" element={<RequireRole role="ADMIN"><AdminLandlordsPage /></RequireRole>} />
          <Route path="/admin/reports" element={<RequireRole role="ADMIN"><AdminReportsPage /></RequireRole>} />
          <Route path="/admin/users" element={<RequireRole role="ADMIN"><AdminUsersPage /></RequireRole>} />
          <Route path="/profile" element={<ProfilePage />} />
          <Route path="/admin/activity" element={<RequireRole role="ADMIN"><AdminActivityPage /></RequireRole>} />
          <Route path="/admin/reservations" element={<RequireRole role="ADMIN"><AdminReservationsPage /></RequireRole>} />
        </Route>
      </Route>

      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
