import test from 'node:test';
import assert from 'node:assert/strict';
import { totalAttendanceOf, totalMembersOf, totalNewVisitorsOf, Visit } from '../types';
import {
  buildVisitsCsvContent,
  computeAttendanceComposition,
  normalizeVisit,
} from './visitStats';

test('totalMembersOf and totalAttendanceOf include memberYouthCount', () => {
  const visit: Visit = {
    id: 'v1',
    date: 1700000000000,
    serviceName: 'Escuela Dominical',
    memberAdultCount: 20,
    memberYouthCount: 12,
    memberChildCount: 8,
    newVisitorAdultCount: 3,
    newVisitorChildCount: 2,
    notes: '',
  };

  assert.equal(totalMembersOf(visit), 40);
  assert.equal(totalNewVisitorsOf(visit), 5);
  assert.equal(totalAttendanceOf(visit), 45);
});

test('normalizeVisit stays backwards compatible with legacy visits missing memberYouthCount', () => {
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
  assert.equal(normalized.memberAdultCount, 15);
  assert.equal(normalized.memberYouthCount, 0);
  assert.equal(normalized.memberChildCount, 4);
  assert.equal(totalMembersOf(normalized), 19);
  assert.equal(totalAttendanceOf(normalized), 20);
});

test('normalizeVisit clamps negative or invalid numbers to zero', () => {
  const normalized = normalizeVisit(
    {
      id: 'bad',
      date: 1700000000000,
      serviceName: 'Reunión de Jóvenes',
      memberAdultCount: -5,
      memberYouthCount: Number.NaN,
      memberChildCount: 3.9,
      newVisitorAdultCount: -1,
      newVisitorChildCount: 2,
    },
    'fallback'
  );

  assert.equal(normalized.memberAdultCount, 0);
  assert.equal(normalized.memberYouthCount, 0);
  assert.equal(normalized.memberChildCount, 3);
  assert.equal(normalized.newVisitorAdultCount, 0);
  assert.equal(normalized.newVisitorChildCount, 2);
});

test('computeAttendanceComposition accurately accounts for adults, youth, and children', () => {
  const visits: Visit[] = [
    {
      id: '1',
      date: 1700000000000,
      serviceName: 'Escuela Dominical',
      memberAdultCount: 40,
      memberYouthCount: 20,
      memberChildCount: 10,
      newVisitorAdultCount: 10,
      newVisitorChildCount: 20,
      notes: '',
    },
  ];

  const stats = computeAttendanceComposition(visits);
  assert.equal(stats.totalMembers, 70);
  assert.equal(stats.totalNew, 30);
  assert.equal(stats.totalAdults, 50);
  assert.equal(stats.totalYouth, 20);
  assert.equal(stats.totalChildren, 30);
  assert.equal(stats.totalAll, 100);
  assert.equal(stats.avg, 100);
  assert.equal(stats.membersPct, 70);
  assert.equal(stats.adultPct, 50);
  assert.equal(stats.youthPct, 20);
  assert.equal(stats.childPct, 30);
});

test('buildVisitsCsvContent includes Miembros Jóvenes column and accurate totals', () => {
  const visits: Visit[] = [
    {
      id: '1',
      date: 1700000000000,
      serviceName: 'Reunión de Jóvenes',
      memberAdultCount: 5,
      memberYouthCount: 18,
      memberChildCount: 2,
      newVisitorAdultCount: 1,
      newVisitorChildCount: 0,
      notes: 'Noche especial',
    },
  ];

  const csv = buildVisitsCsvContent(visits, () => '14/11/2023');
  const lines = csv.replace(/^\uFEFF/, '').split('\r\n');
  assert.equal(
    lines[0],
    'Fecha,Servicio,Miembros Adultos,Miembros Jóvenes,Miembros Niños,Nuevos Adultos,Nuevos Niños,Total Miembros,Total Nuevos,Asistencia Total,Notas'
  );
  assert.equal(lines[1], '14/11/2023,Reunión de Jóvenes,5,18,2,1,0,25,1,26,Noche especial');
});
