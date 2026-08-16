import {
  Activity,
  ClipboardList,
  Database,
  LifeBuoy,
  Luggage,
  MessageSquareText,
  Plane,
  ScrollText,
  Settings,
  Users,
  type LucideIcon,
} from "lucide-react";
import type { Role } from "../../../types";

export interface NavItem {
  label: string;
  to: string;
  icon: LucideIcon;
  roles: Role[];
  group: "Assistant" | "Operations" | "Administration" | "Account";
}

export const NAV_ITEMS: NavItem[] = [
  {
    label: "Assistant",
    to: "/app/chat",
    icon: MessageSquareText,
    roles: ["PASSENGER", "AIRLINE_STAFF", "ADMIN"],
    group: "Assistant",
  },
  {
    label: "My Bookings",
    to: "/app/bookings",
    icon: Luggage,
    roles: ["PASSENGER"],
    group: "Assistant",
  },
  {
    label: "Booking Management",
    to: "/app/booking-management",
    icon: ClipboardList,
    roles: ["AIRLINE_STAFF", "ADMIN"],
    group: "Operations",
  },
  {
    label: "Flight Management",
    to: "/app/flight-management",
    icon: Plane,
    roles: ["AIRLINE_STAFF", "ADMIN"],
    group: "Operations",
  },
  {
    label: "Escalations",
    to: "/app/escalations",
    icon: LifeBuoy,
    roles: ["AIRLINE_STAFF", "ADMIN"],
    group: "Operations",
  },
  {
    label: "Audit Trail",
    to: "/app/audit",
    icon: ScrollText,
    roles: ["AIRLINE_STAFF", "ADMIN"],
    group: "Operations",
  },
  {
    label: "Knowledge Base",
    to: "/app/admin/kb",
    icon: Database,
    roles: ["ADMIN"],
    group: "Administration",
  },
  {
    label: "User Management",
    to: "/app/admin/users",
    icon: Users,
    roles: ["ADMIN"],
    group: "Administration",
  },
  {
    label: "System Status",
    to: "/app/admin/status",
    icon: Activity,
    roles: ["ADMIN"],
    group: "Administration",
  },
  {
    label: "Settings",
    to: "/app/settings",
    icon: Settings,
    roles: ["PASSENGER", "AIRLINE_STAFF", "ADMIN"],
    group: "Account",
  },
];

export function navItemsForRole(role: Role): NavItem[] {
  return NAV_ITEMS.filter((item) => item.roles.includes(role));
}
