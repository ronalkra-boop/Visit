// Modelos 100% compatibles con las colecciones de Firebase Firestore de la app Android (visits, members, attendance, users)

export interface Visit {
  id: string;
  date: number; // Epoch millis
  serviceName: string;
  memberAdultCount: number;
  memberYouthCount: number;
  memberChildCount: number;
  newVisitorAdultCount: number;
  newVisitorYouthCount: number;
  newVisitorChildCount: number;
  notes: string;
}

export interface Visitor {
  id: string;
  name: string;
  phoneNumber: string;
  email: string;
  address: string;
  esNuevo: boolean;
  esMiembro: boolean;
  isChristian: boolean;
  previousChurch: string;
  photoUrl: string | null;
  firstVisitDate: number;
  birthday: number | null;
  notes: string;
  isChild?: boolean;
  isYouth?: boolean;
}

export interface Attendance {
  visitId: string;
  visitorId: string;
}

export interface UserAccount {
  username: string;
  passwordHash: string;
  isAdmin: boolean;
}

export interface BackupData {
  visits: Visit[];
  visitors: Visitor[];
  attendance: Attendance[];
  exportedAt?: number;
  churchName?: string;
}

export type MainTab = 'services' | 'new_visitors' | 'members' | 'stats' | 'settings';
export type ThemeMode = 'light' | 'dark' | 'system';

export const totalMembersOf = (v: Visit): number =>
  (v.memberAdultCount || 0) + (v.memberYouthCount || 0) + (v.memberChildCount || 0);

export const totalNewVisitorsOf = (v: Visit): number =>
  (v.newVisitorAdultCount || 0) + (v.newVisitorYouthCount || 0) + (v.newVisitorChildCount || 0);

export const totalAttendanceOf = (v: Visit): number =>
  totalMembersOf(v) + totalNewVisitorsOf(v);
