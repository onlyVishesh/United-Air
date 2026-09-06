import { createBrowserRouter, Navigate } from "react-router";
import { KnowledgeBasePage } from "../features/admin-kb/KnowledgeBasePage";
import { UsersPage } from "../features/admin-users/UsersPage";
import { AuditPage } from "../features/audit/AuditPage";
import { ForgotPasswordPage } from "../features/auth/ForgotPasswordPage";
import { LoginPage } from "../features/auth/LoginPage";
import { RegisterPage } from "../features/auth/RegisterPage";
import { BookingManagementPage } from "../features/booking-management/BookingManagementPage";
import { BookingsPage } from "../features/bookings/BookingsPage";
import { ChatPage } from "../features/chat/ChatPage";
import { EscalationsPage } from "../features/escalations/EscalationsPage";
import { FlightManagementPage } from "../features/flight-management/FlightManagementPage";
import { NotFoundPage } from "../features/misc/NotFoundPage";
import { UnauthorizedPage } from "../features/misc/UnauthorizedPage";
import { UnexpectedErrorPage } from "../features/misc/UnexpectedErrorPage";
import { SettingsPage } from "../features/settings/SettingsPage";
import { StatusPage } from "../features/status/StatusPage";
import { AppShell } from "./components/layout/AppShell";
import {
  ProtectedRoute,
  PublicOnlyRoute,
  RoleGuard,
} from "./components/layout/guards";

export const router = createBrowserRouter([
  {
    path: "/",
    errorElement: <UnexpectedErrorPage />,
    children: [
      { index: true, element: <Navigate to="/app/chat" replace /> },

      // Public auth routes
      {
        element: <PublicOnlyRoute />,
        children: [
          { path: "login", Component: LoginPage },
          { path: "register", Component: RegisterPage },
          { path: "forgot-password", Component: ForgotPasswordPage },
        ],
      },

      { path: "unauthorized", Component: UnauthorizedPage },

      // Protected app shell
      {
        path: "app",
        element: <ProtectedRoute />,
        children: [
          {
            element: <AppShell />,
            children: [
              { index: true, element: <Navigate to="/app/chat" replace /> },
              { path: "chat", Component: ChatPage },
              { path: "settings", Component: SettingsPage },

              // Passenger
              {
                element: <RoleGuard allow={["PASSENGER"]} />,
                children: [{ path: "bookings", Component: BookingsPage }],
              },

              // Staff + Admin
              {
                element: <RoleGuard allow={["AIRLINE_STAFF", "ADMIN"]} />,
                children: [
                  {
                    path: "booking-management",
                    Component: BookingManagementPage,
                  },
                  {
                    path: "flight-management",
                    Component: FlightManagementPage,
                  },
                  { path: "escalations", Component: EscalationsPage },
                  { path: "audit", Component: AuditPage },
                ],
              },

              // Admin only
              {
                element: <RoleGuard allow={["ADMIN"]} />,
                children: [
                  { path: "admin/kb", Component: KnowledgeBasePage },
                  { path: "admin/users", Component: UsersPage },
                  { path: "admin/status", Component: StatusPage },
                ],
              },
            ],
          },
        ],
      },

      { path: "*", Component: NotFoundPage },
    ],
  },
]);
