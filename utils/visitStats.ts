import { totalAttendanceOf, totalMembersOf, totalNewVisitorsOf, Visit } from '../types';

function clampCount(value: unknown): number {
  const parsed = Number(value ?? 0);
  if (!Number.isFinite(parsed) || parsed < 0) return 0;
  return Math.floor(parsed);
}

export function normalizeVisit(raw: Partial<Visit>, fallbackId = ''): Visit {
  return {
    id: raw.id || fallbackId,
    date: Number(raw.date || Date.now()),
    serviceName: raw.serviceName || 'Servicio',
    memberAdultCount: clampCount(raw.memberAdultCount),
    memberYouthCount: clampCount(raw.memberYouthCount),
    memberChildCount: clampCount(raw.memberChildCount),
    newVisitorAdultCount: clampCount(raw.newVisitorAdultCount),
    newVisitorChildCount: clampCount(raw.newVisitorChildCount),
    notes: raw.notes || '',
  };
}

export interface AttendanceComposition {
  totalMembers: number;
  totalNew: number;
  totalAdults: number;
  totalYouth: number;
  totalChildren: number;
  totalAll: number;
  avg: number;
  membersPct: number;
  adultPct: number;
  youthPct: number;
  childPct: number;
}

export function computeAttendanceComposition(visits: Visit[]): AttendanceComposition {
  const totalMembers = visits.reduce((acc, v) => acc + totalMembersOf(v), 0);
  const totalNew = visits.reduce((acc, v) => acc + totalNewVisitorsOf(v), 0);
  const totalAdults = visits.reduce(
    (acc, v) => acc + (v.memberAdultCount || 0) + (v.newVisitorAdultCount || 0),
    0
  );
  const totalYouth = visits.reduce((acc, v) => acc + (v.memberYouthCount || 0), 0);
  const totalChildren = visits.reduce(
    (acc, v) => acc + (v.memberChildCount || 0) + (v.newVisitorChildCount || 0),
    0
  );
  const totalAll = totalMembers + totalNew;
  const avg = visits.length ? Math.round(totalAll / visits.length) : 0;

  if (totalAll <= 0) {
    return {
      totalMembers,
      totalNew,
      totalAdults,
      totalYouth,
      totalChildren,
      totalAll,
      avg,
      membersPct: 0,
      adultPct: 0,
      youthPct: 0,
      childPct: 0,
    };
  }

  const membersPct = Math.round((totalMembers / totalAll) * 100);
  const adultPct = Math.round((totalAdults / totalAll) * 100);
  const youthPct = Math.round((totalYouth / totalAll) * 100);
  const childPct = Math.max(0, 100 - adultPct - youthPct);

  return {
    totalMembers,
    totalNew,
    totalAdults,
    totalYouth,
    totalChildren,
    totalAll,
    avg,
    membersPct,
    adultPct,
    youthPct,
    childPct,
  };
}

function escapeCsvCell(val: string): string {
  const clean = (val || '').replace(/\r?\n/g, ' ').trim();
  if (clean.includes(',') || clean.includes('"') || clean.includes(';')) {
    return `"${clean.replace(/"/g, '""')}"`;
  }
  return clean;
}

export function buildVisitsCsvContent(
  visits: Visit[],
  formatDate: (millis: number) => string
): string {
  const header =
    'Fecha,Servicio,Miembros Adultos,Miembros Jóvenes,Miembros Niños,Nuevos Adultos,Nuevos Niños,Total Miembros,Total Nuevos,Asistencia Total,Notas\r\n';
  const rows = [...visits]
    .sort((a, b) => b.date - a.date)
    .map((v) =>
      [
        formatDate(v.date),
        v.serviceName,
        String(v.memberAdultCount || 0),
        String(v.memberYouthCount || 0),
        String(v.memberChildCount || 0),
        String(v.newVisitorAdultCount || 0),
        String(v.newVisitorChildCount || 0),
        String(totalMembersOf(v)),
        String(totalNewVisitorsOf(v)),
        String(totalAttendanceOf(v)),
        v.notes || '',
      ]
        .map(escapeCsvCell)
        .join(',')
    )
    .join('\r\n');
  return '\uFEFF' + header + rows;
}
