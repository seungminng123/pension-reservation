import { Navigate, Outlet, useLocation } from "react-router-dom";

import { useAdminAuthStore } from "@/stores/adminAuth";

export default function AdminProtectedRoute() {
  const location = useLocation();
  const accessToken = useAdminAuthStore((state) => state.accessToken);

  if (!accessToken) {
    const status = new URLSearchParams(location.search).get("status");
    return <Navigate to="/admin/login" state={{ status }} replace />;
  }

  return <Outlet />;
}
