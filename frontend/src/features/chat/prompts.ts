import {
  Plane,
  Luggage,
  BadgeCheck,
  CalendarClock,
  Armchair,
  FileWarning,
  Search,
  ShieldQuestion,
  ClipboardList,
  type LucideIcon,
} from 'lucide-react';
import type { Role } from '../../types';

export interface PromptPreset {
  icon: LucideIcon;
  title: string;
  prompt: string;
}

const PASSENGER: PromptPreset[] = [
  { icon: Search, title: 'Search flights', prompt: 'Find flights from San Francisco to Tokyo next month in business class.' },
  { icon: Luggage, title: 'Baggage allowance', prompt: "What's my checked baggage allowance for flight UA 837?" },
  { icon: BadgeCheck, title: 'Check-in & documents', prompt: 'Help me check in for my flight and tell me what documents I need.' },
  { icon: Plane, title: 'Flight status', prompt: 'What is the current status of flight UA 512?' },
  { icon: CalendarClock, title: 'Cancel or reschedule', prompt: 'I need to reschedule my SFO to Tokyo flight. What are my options?' },
  { icon: Armchair, title: 'Seats & meals', prompt: 'Can I change my seat and add a vegetarian meal to my booking?' },
  { icon: FileWarning, title: 'File a dispute', prompt: 'My checked bag was delayed. I want to file a dispute.' },
];

const STAFF: PromptPreset[] = [
  { icon: ClipboardList, title: 'IROPS procedure', prompt: 'Show me the irregular operations rebooking procedure for international premium cabins.' },
  { icon: ShieldQuestion, title: 'Duty of care', prompt: 'What are the duty-of-care thresholds for delays and overnight disruptions?' },
  { icon: Search, title: 'Passenger lookup', prompt: 'Summarize open issues for passenger PSGR-40192.' },
  { icon: FileWarning, title: 'Escalation guidance', prompt: 'How should I handle a wheelchair assistance complaint at the arrival gate?' },
];

const ADMIN: PromptPreset[] = [
  { icon: ClipboardList, title: 'Policy summary', prompt: 'Summarize the current international fare rules for refunds.' },
  { icon: ShieldQuestion, title: 'KB coverage', prompt: 'Which passenger-facing policies are missing from the knowledge base?' },
  { icon: Search, title: 'Ingestion status', prompt: 'Show me the status of recently ingested documents.' },
];

export function promptsForRole(role: Role): PromptPreset[] {
  if (role === 'AIRLINE_STAFF') return STAFF;
  if (role === 'ADMIN') return ADMIN;
  return PASSENGER;
}
