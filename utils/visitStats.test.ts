import test from 'node:test';
import assert from 'node:assert/strict';
import {
  Attendance,
  totalAttendanceOf,
  totalMembersOf,
  totalNewVisitorsOf,
  Visit,
  Visitor,
} from '../types';
import {
  buildVisitsCsvContent,
  computeAttendanceComposition,
  findAutoLinkableNewVisitors,
  findLinkableExistingNewVisitors,
  findSameDayPendingAlarm,
  findUnclaimedSameDayNewVisitors,
  formatPendingBreakdown,
  getAgeGroupLabel,
  getFirstMissingAgeGroup,
  getPendingNewVisitors,
  getVisitorAgeGroup,
  isSameLocalDay,
  normalizeVisit,
  resolveLinkExistingVisitor,
  summarizeVisitorsByAgeGroup,
} from './visitStats';

function makeVisitor(overrides: Partial<Visitor> & { id: string; name: string }): Visitor {
  return {
    phoneNumber: '',
    email: '',
    address: '',
    esNuevo: true,
    esMiembro: false,
    isChristian: false,
    previousChurch: '',
    photoUrl: null,
    firstVisitDate: new Date(2026, 10, 29, 9, 0, 0).getTime(),
    birthday: null,
    notes: '',
    isChild: false,
    isYouth: false,
    ...overrides,
  };
}

test('totalMembersOf, totalNewVisitorsOf, and totalAttendanceOf include youth counts', () => {
  const visit: Visit = {
    id: 'v1',
    date: 1700000000000,
    serviceName: 'Escuela Dominical',
    memberAdultCount: 20,
    memberYouthCount: 12,
    memberChildCount: 8,
    newVisitorAdultCount: 3,
    newVisitorYouthCount: 4,
    newVisitorChildCount: 2,
    notes: '',
  };

  assert.equal(totalMembersOf(visit), 40);
  assert.equal(totalNewVisitorsOf(visit), 9);
  assert.equal(totalAttendanceOf(visit), 49);
});

test('normalizeVisit stays backwards compatible with legacy visits missing youth counts', () => {
  const legacyRaw = {
    date: 1700000000000,
    serviceName: 'Estudio Bíblico',
    memberAdultCount: 15,
    memberChildCount: 4,
    newVisitorAdultCount: 1,
    newVisitorChildCount: 0,
  };

  const normalized = normalizeVisit(legacyRaw, 'legacy-id');
  assert.equal(normalized.id, 'legacy-id');
  assert.equal(normalized.memberYouthCount, 0);
  assert.equal(normalized.newVisitorYouthCount, 0);
  assert.equal(totalMembersOf(normalized), 19);
  assert.equal(totalNewVisitorsOf(normalized), 1);
  assert.equal(totalAttendanceOf(normalized), 20);
});

test('getVisitorAgeGroup and getAgeGroupLabel distinguish adult, youth, and child', () => {
  assert.equal(getVisitorAgeGroup({ isChild: false, isYouth: false }), 'adult');
  assert.equal(getVisitorAgeGroup({ isChild: false, isYouth: true }), 'youth');
  assert.equal(getVisitorAgeGroup({ isChild: true, isYouth: false }), 'child');
  assert.equal(getVisitorAgeGroup({ isChild: true, isYouth: true }), 'child');
  assert.equal(getAgeGroupLabel('adult'), 'Adulto');
  assert.equal(getAgeGroupLabel('youth'), 'Joven');
  assert.equal(getAgeGroupLabel('child'), 'Niño/a');
});

test('getPendingNewVisitors tracks missing new visitors by category and ignores members', () => {
  const visit: Visit = {
    id: 'svc-1',
    date: new Date(2026, 10, 29, 12, 0, 0).getTime(),
    serviceName: 'Escuela Dominical',
    memberAdultCount: 10,
    memberYouthCount: 5,
    memberChildCount: 3,
    newVisitorAdultCount: 2,
    newVisitorYouthCount: 2,
    newVisitorChildCount: 1,
    notes: '',
  };

  const visitors: Visitor[] = [
    makeVisitor({ id: 'p1', name: 'Carlos Nuevo', esNuevo: true, esMiembro: false }),
    makeVisitor({ id: 'p2', name: 'Ana Joven', esNuevo: true, esMiembro: false, isYouth: true }),
    makeVisitor({ id: 'p3', name: 'Miembro Regular', esNuevo: false, esMiembro: true }),
  ];

  const attendance: Attendance[] = [
    { visitId: 'svc-1', visitorId: 'p1' },
    { visitId: 'svc-1', visitorId: 'p2' },
    { visitId: 'svc-1', visitorId: 'p3' },
  ];

  const summary = getPendingNewVisitors(visit, visitors, attendance);
  assert.equal(summary.expectedTotal, 5);
  assert.equal(summary.missingAdult, 1);
  assert.equal(summary.missingYouth, 1);
  assert.equal(summary.missingChild, 1);
  assert.equal(summary.missingTotal, 3);
  assert.equal(summary.hasPending, true);
  assert.equal(formatPendingBreakdown(summary), '1 Adulto, 1 Joven, 1 Niño');
  assert.equal(getFirstMissingAgeGroup(summary), 'adult');
  assert.equal(
    getFirstMissingAgeGroup({ ...summary, missingAdult: 0 }),
    'youth'
  );
  assert.equal(
    getFirstMissingAgeGroup({ ...summary, missingAdult: 0, missingYouth: 0 }),
    'child'
  );
});

test('findAutoLinkableNewVisitors auto-matches new visitors registered earlier the same day', () => {
  const sundayMorning = new Date(2026, 10, 29, 9, 15, 0).getTime();
  const sundayNoon = new Date(2026, 10, 29, 12, 0, 0).getTime();
  const yesterday = new Date(2026, 10, 28, 12, 0, 0).getTime();

  const visit: Visit = {
    id: 'svc-sunday',
    date: sundayNoon,
    serviceName: 'Escuela Dominical',
    memberAdultCount: 20,
    memberYouthCount: 8,
    memberChildCount: 5,
    newVisitorAdultCount: 2,
    newVisitorYouthCount: 1,
    newVisitorChildCount: 0,
    notes: '',
  };

  const visitors: Visitor[] = [
    makeVisitor({ id: 'door-a1', name: 'Carlos Puerta', firstVisitDate: sundayMorning }),
    makeVisitor({ id: 'door-y1', name: 'Sofía Puerta', firstVisitDate: sundayMorning, isYouth: true }),
    makeVisitor({ id: 'prev-day', name: 'Elena Ayer', firstVisitDate: yesterday }),
  ];

  const matched = findAutoLinkableNewVisitors(visit, [visit], visitors, []);
  assert.deepEqual(
    matched.map((m) => m.id),
    ['door-a1', 'door-y1']
  );

  // After linking matched visitors, only 1 Adulto remains pending!
  const updatedAttendance: Attendance[] = matched.map((m) => ({
    visitId: visit.id,
    visitorId: m.id,
  }));
  const remaining = getPendingNewVisitors(visit, visitors, updatedAttendance);
  assert.equal(remaining.missingAdult, 1);
  assert.equal(remaining.missingYouth, 0);
  assert.equal(remaining.missingTotal, 1);
  assert.equal(formatPendingBreakdown(remaining), '1 Adulto');
});

test('findUnclaimedSameDayNewVisitors does not steal visitors already claimed by another same-day service', () => {
  const sundayDate = new Date(2026, 10, 29, 12, 0, 0).getTime();
  const morningService: Visit = {
    id: 'svc-am',
    date: sundayDate,
    serviceName: 'Escuela Dominical',
    memberAdultCount: 10,
    memberYouthCount: 5,
    memberChildCount: 2,
    newVisitorAdultCount: 1,
    newVisitorYouthCount: 0,
    newVisitorChildCount: 0,
    notes: '',
  };
  const eveningService: Visit = {
    id: 'svc-pm',
    date: sundayDate,
    serviceName: 'Reunión de Jóvenes',
    memberAdultCount: 2,
    memberYouthCount: 15,
    memberChildCount: 0,
    newVisitorAdultCount: 1,
    newVisitorYouthCount: 0,
    newVisitorChildCount: 0,
    notes: '',
  };

  const visitors: Visitor[] = [
    makeVisitor({ id: 'v-am', name: 'Visitante Mañana', firstVisitDate: sundayDate }),
    makeVisitor({ id: 'v-pm', name: 'Visitante Noche', firstVisitDate: sundayDate }),
  ];

  const attendance: Attendance[] = [{ visitId: 'svc-am', visitorId: 'v-am' }];
  const unclaimed = findUnclaimedSameDayNewVisitors(
    sundayDate,
    eveningService.id,
    [morningService, eveningService],
    visitors,
    attendance
  );

  assert.deepEqual(
    unclaimed.map((u) => u.id),
    ['v-pm']
  );
  assert.equal(summarizeVisitorsByAgeGroup(unclaimed), '1 Adulto');
  assert.equal(isSameLocalDay(sundayDate, new Date(2026, 10, 29, 23, 59, 0).getTime()), true);
});

test('findLinkableExistingNewVisitors surfaces all unlinked new visitors prioritizing same-day and matching category', () => {
  const today = new Date(2026, 10, 29, 12, 0, 0).getTime();
  const visit: Visit = {
    id: 'svc-3',
    date: today,
    serviceName: 'Estudio Bíblico',
    memberAdultCount: 5,
    memberYouthCount: 2,
    memberChildCount: 0,
    newVisitorAdultCount: 0,
    newVisitorYouthCount: 1,
    newVisitorChildCount: 0,
    notes: '',
  };

  const visitors: Visitor[] = [
    makeVisitor({
      id: 'joe-today-adult',
      name: 'Joe',
      firstVisitDate: new Date(2026, 10, 29, 9, 30, 0).getTime(),
    }),
    makeVisitor({
      id: 'old-youth',
      name: 'Pedro Joven',
      isYouth: true,
      firstVisitDate: new Date(2026, 10, 22, 12, 0, 0).getTime(),
    }),
    makeVisitor({
      id: 'old-adult',
      name: 'Elena Morales',
      firstVisitDate: new Date(2026, 10, 20, 12, 0, 0).getTime(),
    }),
    makeVisitor({
      id: 'member-1',
      name: 'Miembro Activo',
      esMiembro: true,
      esNuevo: false,
    }),
  ];

  const pending = getPendingNewVisitors(visit, visitors, []);
  const linkable = findLinkableExistingNewVisitors(visit, visitors, [], pending);

  // Joe (same day) MUST appear first even though he was saved as Adulto while service expects Joven!
  assert.deepEqual(
    linkable.map((opt) => opt.visitor.id),
    ['joe-today-adult', 'old-youth', 'old-adult']
  );
  assert.equal(linkable[0].isSameDay, true);
  assert.equal(linkable[0].matchesMissingCategory, false);
  assert.equal(linkable[0].suggestedGroupForSlot, 'youth');

  // Resolving Joe aligns his category to youth so linking him cancels the alarm completely
  const resolution = resolveLinkExistingVisitor(linkable[0].visitor, pending);
  assert.equal(resolution.alignedCategory, true);
  assert.ok(resolution.updatedVisitor);
  assert.equal(resolution.updatedVisitor.isYouth, true);

  const nextVisitors = visitors.map((v) =>
    v.id === 'joe-today-adult' && resolution.updatedVisitor ? resolution.updatedVisitor : v
  );
  const nextPending = getPendingNewVisitors(visit, nextVisitors, [
    { visitId: visit.id, visitorId: 'joe-today-adult' },
  ]);
  assert.equal(nextPending.hasPending, false);
  assert.equal(nextPending.missingTotal, 0);
});

test('findSameDayPendingAlarm ignores older services so today registrations are not hijacked', () => {
  const today = new Date(2026, 10, 29, 10, 0, 0).getTime();
  const lastSunday = new Date(2026, 10, 22, 12, 0, 0).getTime();

  const oldAlarm = {
    visit: {
      id: 'svc-old',
      date: lastSunday,
      serviceName: 'Escuela Dominical',
      memberAdultCount: 10,
      memberYouthCount: 0,
      memberChildCount: 0,
      newVisitorAdultCount: 1,
      newVisitorYouthCount: 0,
      newVisitorChildCount: 0,
      notes: '',
    },
  };
  const todayAlarm = {
    visit: {
      id: 'svc-today',
      date: today,
      serviceName: 'Escuela Dominical',
      memberAdultCount: 12,
      memberYouthCount: 0,
      memberChildCount: 0,
      newVisitorAdultCount: 1,
      newVisitorYouthCount: 0,
      newVisitorChildCount: 0,
      notes: '',
    },
  };

  assert.equal(findSameDayPendingAlarm([oldAlarm], today), null);
  assert.equal(findSameDayPendingAlarm([oldAlarm, todayAlarm], today)?.visit.id, 'svc-today');
});

test('computeAttendanceComposition combines member and new visitor youth counts', () => {
  const visits: Visit[] = [
    {
      id: '1',
      date: 1700000000000,
      serviceName: 'Escuela Dominical',
      memberAdultCount: 40,
      memberYouthCount: 15,
      memberChildCount: 10,
      newVisitorAdultCount: 10,
      newVisitorYouthCount: 5,
      newVisitorChildCount: 20,
      notes: '',
    },
  ];

  const stats = computeAttendanceComposition(visits);
  assert.equal(stats.totalMembers, 65);
  assert.equal(stats.totalNew, 35);
  assert.equal(stats.totalAdults, 50);
  assert.equal(stats.totalYouth, 20);
  assert.equal(stats.totalChildren, 30);
  assert.equal(stats.totalAll, 100);
});

test('buildVisitsCsvContent includes both Miembros Jóvenes and Nuevos Jóvenes columns', () => {
  const visits: Visit[] = [
    {
      id: '1',
      date: 1700000000000,
      serviceName: 'Reunión de Jóvenes',
      memberAdultCount: 5,
      memberYouthCount: 18,
      memberChildCount: 2,
      newVisitorAdultCount: 1,
      newVisitorYouthCount: 4,
      newVisitorChildCount: 0,
      notes: 'Noche especial',
    },
  ];

  const csv = buildVisitsCsvContent(visits, () => '14/11/2023');
  const lines = csv.replace(/^\uFEFF/, '').split('\r\n');
  assert.equal(
    lines[0],
    'Fecha,Servicio,Miembros Adultos,Miembros Jóvenes,Miembros Niños,Nuevos Adultos,Nuevos Jóvenes,Nuevos Niños,Total Miembros,Total Nuevos,Asistencia Total,Notas'
  );
  assert.equal(lines[1], '14/11/2023,Reunión de Jóvenes,5,18,2,1,4,0,25,5,30,Noche especial');
});
