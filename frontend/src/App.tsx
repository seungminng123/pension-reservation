import { Route, Routes } from "react-router-dom";

import AdminDomainRedirect from "@/components/admin/AdminDomainRedirect";
import AdminProtectedRoute from "@/components/admin/AdminProtectedRoute";
import PwaMetaManager from "@/components/common/PwaMetaManager";

import AdminDashboardPage from "@/pages/admin/AdminDashboardPage";
import AdminPricingPage from "@/pages/admin/AdminPricingPage";
import AdminLayout, { AdminManagementPage } from "@/pages/admin/AdminLayout";
import AdminLoginPage from "@/pages/admin/AdminLoginPage";
import AdminReservationsPage from "@/pages/admin/AdminReservationsPage";
import AdminRoomPricingPage from "@/pages/admin/AdminRoomPricingPage";
import AdminRoomsPage from "@/pages/admin/AdminRoomsPage";
import AdminSettlementsPage from "@/pages/admin/AdminSettlementsPage";

import HomePage from "@/pages/HomePage";
import PensionHomePage from "@/pages/PensionHomePage";
import ReservationLookupPage from "@/pages/ReservationLookupPage";
import RoomDetailPage from "@/pages/RoomDetailPage";

export default function App() {
  return (
    <>
      <AdminDomainRedirect />
      <PwaMetaManager />

      <Routes>
        {/* 사용자 */}
        <Route path="/" element={<PensionHomePage />} />
        <Route path="/reservation" element={<HomePage />} />

        <Route path="/rooms/:roomId" element={<RoomDetailPage />} />

        <Route path="/reservation/lookup" element={<ReservationLookupPage />} />

        {/* 관리자 로그인 */}
        <Route path="/admin/login" element={<AdminLoginPage />} />

        {/* 관리자 인증 필요 */}
        <Route element={<AdminProtectedRoute />}>
          <Route path="/admin" element={<AdminLayout />}>
            <Route index element={<AdminDashboardPage />} />
            <Route path="manage" element={<AdminManagementPage />} />
            <Route path="pricing" element={<AdminPricingPage />} />

            <Route path="reservations" element={<AdminReservationsPage />} />

            <Route path="settlements" element={<AdminSettlementsPage />} />

            <Route path="rooms" element={<AdminRoomsPage />} />

            <Route
              path="rooms/:roomId/pricing"
              element={<AdminRoomPricingPage />}
            />
          </Route>
        </Route>
      </Routes>
    </>
  );
}
