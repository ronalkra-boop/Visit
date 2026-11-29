import {
  Attendance,
  totalAttendanceOf,
  totalMembersOf,
  totalNewVisitorsOf,
  Visit,
  Visitor,
} from '../types';

export type AgeGroup = 'adult' | 'youth' | 'child';

export function getVisitorAgeGroup(v: Pick<Visitor, 'isChild' | 'isYouth'>): AgeGroup {
  if (v.isChild) return 'child';
  if (v.isYouth) return 'youth';
  return 'adult';
}

export function getAgeGroupLabel(group: AgeGroup): string {
  if (group === 'child') return 'Niño/a';
  if (group === 'youth') return 'Joven';
  return 'Adulto';
}

export function isSameLocalDay(aMillis: number, bMillis: number): boolean {
  const a = new Date(aMillis);
  const b = new Date(bMillis);
  return (
    a.getFullYear() === b.getFullYear() &&
    a.getMonth() === b.getMonth() &&
    a.getDate() === b.getDate()
  );
}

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
    newVisitorYouthCount: clampCount(raw.newVisitorYouthCount),
    newVisitorChildCount: clampCount(raw.newVisitorChildCount),
    notes: raw.notes || '',
  };
}

export interface PendingNewVisitorsSummary {
  expectedAdult: number;
  expectedYouth: number;
  expectedChild: number;
  expectedTotal: number;
  registeredAdult: number;
  registeredYouth: number;
  registeredChild: number;
  registeredTotal: number;
  missingAdult: number;
  missingYouth: number;
  missingChild: number;
  missingTotal: number;
  hasPending: boolean;
}

export function getPendingNewVisitors(
  visit: Visit,
  visitors: Visitor[],
  attendance: Attendance[]
): PendingNewVisitorsSummary {
  const expectedAdult = clampCount(visit.newVisitorAdultCount);
  const expectedYouth = clampCount(visit.newVisitorYouthCount);
  const expectedChild = clampCount(visit.newVisitorChildCount);
  const expectedTotal = expectedAdult + expectedYouth + expectedChild;

  const visitorById = new Map<string, Visitor>();
  visitors.forEach((p) => visitorById.set(p.id, p));

  const linkedIds = new Set<string>();
  attendance.forEach((a) => {
    if (a.visitId === visit.id) linkedIds.add(a.visitorId);
  });

  let registeredAdult = 0;
  let registeredYouth = 0;
  let registeredChild = 0;

  linkedIds.forEach((id) => {
    const person = visitorById.get(id);
    if (!person || person.esMiembro) return;
    const group = getVisitorAgeGroup(person);
    if (group === 'child') registeredChild += 1;
    else if (group === 'youth') registeredYouth += 1;
    else registeredAdult += 1;
  });

  const registeredTotal = registeredAdult + registeredYouth + registeredChild;
  const missingAdult = Math.max(0, expectedAdult - registeredAdult);
  const missingYouth = Math.max(0, expectedYouth - registeredYouth);
  const missingChild = Math.max(0, expectedChild - registeredChild);
  const missingTotal = missingAdult + missingYouth + missingChild;

  return {
    expectedAdult,
    expectedYouth,
    expectedChild,
    expectedTotal,
    registeredAdult,
    registeredYouth,
    registeredChild,
    registeredTotal,
    missingAdult,
    missingYouth,
    missingChild,
    missingTotal,
    hasPending: missingTotal > 0,
  };
}

export function formatCountsBreakdown(counts: {
  adult: number;
  youth: number;
  child: number;
}): string {
  const parts: string[] = [];
  if (counts.adult > 0) {
    parts.push(`${counts.adult} ${counts.adult === 1 ? 'Adulto' : 'Adultos'}`);
  }
  if (counts.youth > 0) {
    parts.push(`${counts.youth} ${counts.youth === 1 ? 'Joven' : 'Jóvenes'}`);
  }
  if (counts.child > 0) {
    parts.push(`${counts.child} ${counts.child === 1 ? 'Niño' : 'Niños'}`);
  }
  return parts.join(', ');
}

export function formatPendingBreakdown(summary: PendingNewVisitorsSummary): string {
  return formatCountsBreakdown({
    adult: summary.missingAdult,
    youth: summary.missingYouth,
    child: summary.missingChild,
  });
}

export function getFirstMissingAgeGroup(summary: PendingNewVisitorsSummary): AgeGroup {
  if (summary.missingAdult > 0) return 'adult';
  if (summary.missingYouth > 0) return 'youth';
  if (summary.missingChild > 0) return 'child';
  return 'adult';
}

export function summarizeVisitorsByAgeGroup(list: Visitor[]): string {
  let adult = 0;
  let youth = 0;
  let child = 0;
  list.forEach((p) => {
    const g = getVisitorAgeGroup(p);
    if (g === 'child') child += 1;
    else if (g === 'youth') youth += 1;
    else adult += 1;
  });
  return formatCountsBreakdown({ adult, youth, child });
}

/**
 * Finds new visitors already registered in the "Nuevos" tab on the same local day
 * who have not yet been claimed by this service or another service on the same day.
 */
export function findUnclaimedSameDayNewVisitors(
  visitDate: number,
  visitId: string | null,
  visits: Visit[],
  visitors: Visitor[],
  attendance: Attendance[]
): Visitor[] {
  const sameDayVisitIds = new Set<string>();
  visits.forEach((v) => {
    if (isSameLocalDay(v.date, visitDate)) {
      sameDayVisitIds.add(v.id);
    }
  });
  if (visitId) {
    sameDayVisitIds.add(visitId);
  }

  const claimedVisitorIds = new Set<string>();
  attendance.forEach((a) => {
    if (sameDayVisitIds.has(a.visitId)) {
      claimedVisitorIds.add(a.visitorId);
    }
  });

  return visitors.filter(
    (p) =>
      !p.esMiembro &&
      isSameLocalDay(p.firstVisitDate, visitDate) &&
      !claimedVisitorIds.has(p.id)
  );
}

/**
 * Matches unclaimed same-day new visitors against a service's missing category counts
 * so people registered at the door before headcount are automatically linked without duplicates.
 */
export function findAutoLinkableNewVisitors(
  visit: Visit,
  visits: Visit[],
  visitors: Visitor[],
  attendance: Attendance[]
): Visitor[] {
  const pending = getPendingNewVisitors(visit, visitors, attendance);
  if (!pending.hasPending) return [];

  const candidates = findUnclaimedSameDayNewVisitors(
    visit.date,
    visit.id,
    visits,
    visitors,
    attendance
  );

  let remAdult = pending.missingAdult;
  let remYouth = pending.missingYouth;
  let remChild = pending.missingChild;
  const matched: Visitor[] = [];

  for (const person of candidates) {
    const group = getVisitorAgeGroup(person);
    if (group === 'adult' && remAdult > 0) {
      matched.push(person);
      remAdult -= 1;
    } else if (group === 'youth' && remYouth > 0) {
      matched.push(person);
      remYouth -= 1;
    } else if (group === 'child' && remChild > 0) {
      matched.push(person);
      remChild -= 1;
    }
  }

  return matched;
}

export interface LinkableVisitorOption {
  visitor: Visitor;
  isSameDay: boolean;
  matchesMissingCategory: boolean;
  suggestedGroupForSlot: AgeGroup;
}

export function resolveLinkExistingVisitor(
  visitor: Visitor,
  pending: PendingNewVisitorsSummary
): {
  updatedVisitor: Visitor | null;
  targetGroup: AgeGroup;
  alignedCategory: boolean;
} {
  const currentGroup = getVisitorAgeGroup(visitor);
  const matchesCurrent =
    (currentGroup === 'adult' && pending.missingAdult > 0) ||
    (currentGroup === 'youth' && pending.missingYouth > 0) ||
    (currentGroup === 'child' && pending.missingChild > 0);

  if (matchesCurrent) {
    return {
      updatedVisitor: null,
      targetGroup: currentGroup,
      alignedCategory: false,
    };
  }

  const targetGroup: AgeGroup =
    pending.missingAdult > 0
      ? 'adult'
      : pending.missingYouth > 0
      ? 'youth'
      : pending.missingChild > 0
      ? 'child'
      : currentGroup;

  if (targetGroup === currentGroup) {
    return {
      updatedVisitor: null,
      targetGroup: currentGroup,
      alignedCategory: false,
    };
  }

  return {
    updatedVisitor: {
      ...visitor,
      isChild: targetGroup === 'child',
      isYouth: targetGroup === 'youth',
    },
    targetGroup,
    alignedCategory: true,
  };
}

/**
 * Returns ALL unlinked new visitors from the directory that can be linked to resolve
 * a pending alarm, prioritized by: (1) registered same day as the service, (2) matches
 * a missing age category, (3) most recent firstVisitDate.
 */
export function findLinkableExistingNewVisitors(
  visit: Visit,
  visitors: Visitor[],
  attendance: Attendance[],
  pending: PendingNewVisitorsSummary
): LinkableVisitorOption[] {
  if (!pending.hasPending) return [];

  const linkedToThisVisit = new Set<string>();
  attendance.forEach((a) => {
    if (a.visitId === visit.id) linkedToThisVisit.add(a.visitorId);
  });

  return visitors
    .filter((p) => !p.esMiembro && !linkedToThisVisit.has(p.id))
    .map((visitor) => {
      const resolution = resolveLinkExistingVisitor(visitor, pending);
      return {
        visitor,
        isSameDay: isSameLocalDay(visitor.firstVisitDate, visit.date),
        matchesMissingCategory: !resolution.alignedCategory,
        suggestedGroupForSlot: resolution.targetGroup,
      };
    })
    .sort((a, b) => {
      if (a.isSameDay !== b.isSameDay) return a.isSameDay ? -1 : 1;
      if (a.matchesMissingCategory !== b.matchesMissingCategory) {
        return a.matchesMissingCategory ? -1 : 1;
      }
      return b.visitor.firstVisitDate - a.visitor.firstVisitDate;
    });
}

/**
 * Finds a pending alarm whose service occurred on the same local day as referenceMillis,
 * preventing older services from hijacking today's new visitor registration date.
 */
export function findSameDayPendingAlarm<T extends { visit: Visit }>(
  alarms: T[],
  referenceMillis: number = Date.now()
): T | null {
  return alarms.find((item) => isSameLocalDay(item.visit.date, referenceMillis)) || null;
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
  const totalYouth = visits.reduce(
    (acc, v) => acc + (v.memberYouthCount || 0) + (v.newVisitorYouthCount || 0),
    0
  );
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
    'Fecha,Servicio,Miembros Adultos,Miembros Jóvenes,Miembros Niños,Nuevos Adultos,Nuevos Jóvenes,Nuevos Niños,Total Miembros,Total Nuevos,Asistencia Total,Notas\r\n';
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
        String(v.newVisitorYouthCount || 0),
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
