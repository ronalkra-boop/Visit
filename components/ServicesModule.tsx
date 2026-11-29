import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  BarChart3,
  Check,
  ChevronDown,
  ChevronUp,
  Church,
  Edit2,
  Heart,
  Minus,
  Plus,
  RefreshCw,
  Trash2,
  Users,
} from 'lucide-react';
import {
  totalAttendanceOf,
  totalMembersOf,
  totalNewVisitorsOf,
  Visit,
  Visitor,
} from '../types';
import {
  dateInputToLocalNoonMillis,
  formatDayNumber,
  formatFriendlyDate,
  formatMonthAbbrev,
  formatShortDate,
  generateId,
  millisToDateInput,
} from '../utils/helpers';
import { Avatar, EmptyState, KpiCard, PhotoZoomModal, SearchBar } from './SharedUI';

const DEFAULT_SERVICES = [
  'Escuela Dominical',
  'Reunión de Jóvenes',
  'Estudio Bíblico',
  'Reunión de oración',
];

export const ServicesView: React.FC<{
  visits: Visit[];
  isAdmin: boolean;
  absentCount: number;
  onSaveVisit: (visit: Visit) => void;
  onDeleteVisit: (visit: Visit) => void;
  onOpenAttendance: (visit: Visit) => void;
  onOpenPastoral: () => void;
}> = ({
  visits,
  isAdmin,
  absentCount,
  onSaveVisit,
  onDeleteVisit,
  onOpenAttendance,
  onOpenPastoral,
}) => {
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('Todos');
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const [editingVisit, setEditingVisit] = useState<Visit | null>(null);
  const [showModal, setShowModal] = useState(false);
  const [deletingVisit, setDeletingVisit] = useState<Visit | null>(null);

  const categories = ['Todos', ...DEFAULT_SERVICES, 'Otros'];

  const filtered = useMemo(() => {
    return visits.filter((v) => {
      const catOk =
        category === 'Todos'
          ? true
          : category === 'Otros'
          ? !DEFAULT_SERVICES.some((s) => s.toLowerCase() === v.serviceName.toLowerCase())
          : v.serviceName.toLowerCase() === category.toLowerCase();

      const q = query.trim().toLowerCase();
      const qOk =
        !q ||
        v.serviceName.toLowerCase().includes(q) ||
        (v.notes || '').toLowerCase().includes(q) ||
        formatShortDate(v.date).includes(q);
      return catOk && qOk;
    });
  }, [visits, category, query]);

  const recentAvg = useMemo(() => {
    const sample = visits.slice(0, 8);
    if (!sample.length) return 0;
    return Math.round(sample.reduce((acc, v) => acc + totalAttendanceOf(v), 0) / sample.length);
  }, [visits]);

  const latestTotal = visits[0] ? totalAttendanceOf(visits[0]) : 0;

  return (
    <div className="space-y-4 pb-24">
      {/* Acceso rápido a Cuidado Pastoral cuando hay ausentes */}
      {absentCount > 0 && (
        <button
          onClick={onOpenPastoral}
          className="w-full flex items-center justify-between px-4 py-3 rounded-2xl bg-rose-50 dark:bg-rose-950/40 border border-rose-200 dark:border-rose-900/60 text-left transition hover:bg-rose-100/70"
        >
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-xl bg-rose-100 dark:bg-rose-900/60 text-rose-600 dark:text-rose-300 flex items-center justify-center">
              <Heart className="w-4 h-4" />
            </div>
            <div>
              <div className="text-xs font-semibold text-rose-700 dark:text-rose-300">
                Cuidado Pastoral
              </div>
              <div className="text-xs text-rose-600/90 dark:text-rose-400">
                {absentCount} miembros con más de 14 días sin asistir
              </div>
            </div>
          </div>
          <span className="text-xs font-semibold text-rose-700 dark:text-rose-300">Ver →</span>
        </button>
      )}

      {visits.length > 0 && (
        <div className="grid grid-cols-2 gap-3">
          <KpiCard
            label="Último servicio"
            value={latestTotal}
            subtitle={visits[0]?.serviceName || ''}
            icon={<Church className="w-4 h-4" />}
          />
          <KpiCard
            label="Promedio reciente"
            value={recentAvg}
            subtitle={`${visits.length} servicios registrados`}
            icon={<BarChart3 className="w-4 h-4" />}
            accent="emerald"
          />
        </div>
      )}

      <SearchBar
        value={query}
        onChange={setQuery}
        placeholder="Buscar por servicio, fecha o nota..."
      />

      <div className="flex gap-2 overflow-x-auto pb-1 no-scrollbar">
        {categories.map((cat) => (
          <button
            key={cat}
            onClick={() => setCategory(cat)}
            className={`px-3.5 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap border transition ${
              category === cat
                ? 'bg-brand-500 text-white border-brand-500 shadow-sm'
                : 'bg-white dark:bg-slate-900 text-slate-600 dark:text-slate-300 border-slate-200 dark:border-slate-800 hover:border-brand-500/40'
            }`}
          >
            {cat}
          </button>
        ))}
      </div>

      {filtered.length === 0 ? (
        <EmptyState
          icon={<Church className="w-8 h-8" />}
          title={visits.length === 0 ? 'Aún no hay servicios registrados' : 'Sin coincidencias'}
          subtitle={
            visits.length === 0
              ? 'Crea tu primer culto o reunión para llevar el registro de asistencia y visitas nuevas.'
              : 'Prueba cambiando la categoría seleccionada o el texto de búsqueda.'
          }
          action={
            visits.length === 0 ? (
              <button
                onClick={() => {
                  setEditingVisit(null);
                  setShowModal(true);
                }}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-brand-500 text-white text-sm font-semibold shadow-sm hover:bg-brand-600"
              >
                <Plus className="w-4 h-4" /> Registrar primer servicio
              </button>
            ) : undefined
          }
        />
      ) : (
        <div className="space-y-3">
          {filtered.map((visit) => {
            const isExpanded = expandedId === visit.id;
            const total = totalAttendanceOf(visit);
            const members = totalMembersOf(visit);
            const news = totalNewVisitorsOf(visit);

            return (
              <div
                key={visit.id}
                className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden shadow-sm transition"
              >
                <button
                  type="button"
                  aria-expanded={isExpanded}
                  onClick={() => setExpandedId(isExpanded ? null : visit.id)}
                  className="w-full text-left p-3.5 flex items-center justify-between gap-3 cursor-pointer hover:bg-slate-50/70 dark:hover:bg-slate-800/40"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <div className="w-12 py-1.5 rounded-xl bg-brand-100 dark:bg-blue-950/70 text-brand-700 dark:text-blue-300 flex flex-col items-center justify-center shrink-0">
                      <span className="text-base font-extrabold leading-tight">
                        {formatDayNumber(visit.date)}
                      </span>
                      <span className="text-[10px] font-bold tracking-wide">
                        {formatMonthAbbrev(visit.date)}
                      </span>
                    </div>
                    <div className="min-w-0">
                      <h4 className="font-semibold text-sm text-slate-900 dark:text-white truncate">
                        {visit.serviceName}
                      </h4>
                      <p className="text-xs text-slate-500 dark:text-slate-400">
                        {formatFriendlyDate(visit.date)}
                      </p>
                      {visit.notes && !isExpanded && (
                        <p className="text-xs text-slate-400 dark:text-slate-500 truncate mt-0.5">
                          {visit.notes}
                        </p>
                      )}
                    </div>
                  </div>

                  <div className="flex items-center gap-2 shrink-0">
                    <span
                      className={`px-2.5 py-1 rounded-full text-xs font-semibold ${
                        news > 0
                          ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-900/40 dark:text-emerald-300'
                          : 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300'
                      }`}
                    >
                      {total} asist.
                    </span>
                    {isExpanded ? (
                      <ChevronUp className="w-4 h-4 text-slate-400" />
                    ) : (
                      <ChevronDown className="w-4 h-4 text-slate-400" />
                    )}
                  </div>
                </button>

                {isExpanded && (
                  <div className="px-3.5 pb-3.5 pt-3 border-t border-slate-100 dark:border-slate-800 space-y-3">
                    <div className="grid grid-cols-2 gap-2.5">
                      <div className="p-2.5 rounded-xl bg-slate-50 dark:bg-slate-800/60">
                        <div className="text-xs font-semibold text-brand-500 dark:text-blue-400">
                          Miembros ({members})
                        </div>
                        <div className="mt-1 space-y-0.5 text-xs text-slate-600 dark:text-slate-300">
                          <div className="flex justify-between">
                            <span>Adultos</span>
                            <span className="font-semibold text-slate-800 dark:text-slate-200">
                              {visit.memberAdultCount}
                            </span>
                          </div>
                          <div className="flex justify-between">
                            <span>Jóvenes</span>
                            <span className="font-semibold text-slate-800 dark:text-slate-200">
                              {visit.memberYouthCount || 0}
                            </span>
                          </div>
                          <div className="flex justify-between">
                            <span>Niños</span>
                            <span className="font-semibold text-slate-800 dark:text-slate-200">
                              {visit.memberChildCount}
                            </span>
                          </div>
                        </div>
                      </div>
                      <div className="p-2.5 rounded-xl bg-slate-50 dark:bg-slate-800/60">
                        <div className="text-xs font-semibold text-emerald-600 dark:text-emerald-400">
                          Nuevos ({news})
                        </div>
                        <div className="mt-1 space-y-0.5 text-xs text-slate-600 dark:text-slate-300">
                          <div className="flex justify-between">
                            <span>Adultos</span>
                            <span className="font-semibold text-slate-800 dark:text-slate-200">
                              {visit.newVisitorAdultCount}
                            </span>
                          </div>
                          <div className="flex justify-between">
                            <span>Niños</span>
                            <span className="font-semibold text-slate-800 dark:text-slate-200">
                              {visit.newVisitorChildCount}
                            </span>
                          </div>
                        </div>
                      </div>
                    </div>

                    {visit.notes && (
                      <div className="text-xs text-slate-600 dark:text-slate-300 bg-slate-50 dark:bg-slate-800/40 px-3 py-2 rounded-xl">
                        <span className="font-semibold">Notas:</span> {visit.notes}
                      </div>
                    )}

                    <div className="flex items-center justify-between pt-1">
                      <button
                        onClick={() => onOpenAttendance(visit)}
                        className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-brand-500 hover:bg-brand-600 text-white text-xs font-semibold shadow-sm transition"
                      >
                        <Check className="w-4 h-4" /> Pasar Asistencia
                      </button>

                      <div className="flex items-center gap-1">
                        <button
                          onClick={() => {
                            setEditingVisit(visit);
                            setShowModal(true);
                          }}
                          title="Editar servicio"
                          aria-label={`Editar ${visit.serviceName}`}
                          className="p-2 rounded-xl text-brand-500 hover:bg-blue-50 dark:hover:bg-slate-800"
                        >
                          <Edit2 className="w-4 h-4" />
                        </button>
                        {isAdmin && (
                          <button
                            onClick={() => setDeletingVisit(visit)}
                            title="Eliminar servicio"
                            aria-label={`Eliminar ${visit.serviceName}`}
                            className="p-2 rounded-xl text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        )}
                      </div>
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* Botón flotante para Nuevo Servicio */}
      <button
        onClick={() => {
          setEditingVisit(null);
          setShowModal(true);
        }}
        className="fixed bottom-20 right-5 z-30 inline-flex items-center gap-2 px-4 py-3 rounded-2xl bg-brand-500 hover:bg-brand-600 text-white text-sm font-semibold shadow-lg shadow-brand-500/25 transition"
      >
        <Plus className="w-5 h-5" /> Nuevo Servicio
      </button>

      {showModal && (
        <ServiceFormModal
          initial={editingVisit}
          onClose={() => {
            setShowModal(false);
            setEditingVisit(null);
          }}
          onSave={(saved) => {
            onSaveVisit(saved);
            setShowModal(false);
            setEditingVisit(null);
          }}
        />
      )}

      {deletingVisit && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white dark:bg-slate-900 rounded-2xl max-w-sm w-full p-5 border border-slate-200 dark:border-slate-800 shadow-xl space-y-4">
            <h3 className="text-base font-bold">Eliminar servicio</h3>
            <p className="text-sm text-slate-600 dark:text-slate-300">
              ¿Deseas eliminar <strong>{deletingVisit.serviceName}</strong> del{' '}
              {formatShortDate(deletingVisit.date)}? También se borrará su pase de lista asociado.
            </p>
            <div className="flex justify-end gap-2">
              <button
                onClick={() => setDeletingVisit(null)}
                className="px-4 py-2 rounded-xl text-sm font-medium text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                Cancelar
              </button>
              <button
                onClick={() => {
                  onDeleteVisit(deletingVisit);
                  setDeletingVisit(null);
                }}
                className="px-4 py-2 rounded-xl text-sm font-semibold bg-rose-600 text-white hover:bg-rose-700"
              >
                Eliminar
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

const ServiceFormModal: React.FC<{
  initial: Visit | null;
  onClose: () => void;
  onSave: (visit: Visit) => void;
}> = ({ initial, onClose, onSave }) => {
  const isCustomInit =
    initial != null &&
    !DEFAULT_SERVICES.some((s) => s.toLowerCase() === initial.serviceName.toLowerCase());

  const [selectedType, setSelectedType] = useState(
    !initial
      ? DEFAULT_SERVICES[0]
      : isCustomInit
      ? 'Otro'
      : DEFAULT_SERVICES.find((s) => s.toLowerCase() === initial.serviceName.toLowerCase()) ||
        DEFAULT_SERVICES[0]
  );
  const [customName, setCustomName] = useState(isCustomInit ? initial?.serviceName || '' : '');
  const [dateInput, setDateInput] = useState(millisToDateInput(initial?.date || Date.now()));
  const [mAd, setMAd] = useState(initial?.memberAdultCount ? String(initial.memberAdultCount) : '');
  const [mYo, setMYo] = useState(initial?.memberYouthCount ? String(initial.memberYouthCount) : '');
  const [mCh, setMCh] = useState(initial?.memberChildCount ? String(initial.memberChildCount) : '');
  const [vAd, setVAd] = useState(
    initial?.newVisitorAdultCount ? String(initial.newVisitorAdultCount) : ''
  );
  const [vCh, setVCh] = useState(
    initial?.newVisitorChildCount ? String(initial.newVisitorChildCount) : ''
  );
  const [notes, setNotes] = useState(initial?.notes || '');

  const finalName = selectedType === 'Otro' ? customName.trim() : selectedType;

  return (
    <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white dark:bg-slate-900 rounded-2xl max-w-md w-full p-5 border border-slate-200 dark:border-slate-800 shadow-2xl max-h-[90vh] overflow-y-auto space-y-4">
        <h3 className="text-lg font-bold">
          {initial ? 'Editar Servicio' : 'Registrar Nuevo Servicio'}
        </h3>

        <div className="space-y-3">
          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
              Tipo de servicio
            </label>
            <select
              value={selectedType}
              onChange={(e) => setSelectedType(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
            >
              {[...DEFAULT_SERVICES, 'Otro'].map((opt) => (
                <option key={opt} value={opt}>
                  {opt}
                </option>
              ))}
            </select>
          </div>

          {selectedType === 'Otro' && (
            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
                Nombre del servicio o reunión *
              </label>
              <input
                type="text"
                value={customName}
                onChange={(e) => setCustomName(e.target.value)}
                placeholder="Ej. Culto Especial de Familia"
                className="w-full px-3.5 py-2.5 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
              />
            </div>
          )}

          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
              Fecha del servicio
            </label>
            <input
              type="date"
              value={dateInput}
              onChange={(e) => setDateInput(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
            />
          </div>

          <div className="pt-1 space-y-2.5">
            <div className="text-xs font-bold text-brand-500 dark:text-blue-400">
              Conteo inicial (opcional)
            </div>
            <div>
              <div className="text-[11px] font-semibold text-slate-500 dark:text-slate-400 uppercase tracking-wide mb-1.5">
                Miembros
              </div>
              <div className="grid grid-cols-3 gap-2">
                <NumberInput
                  id="service-member-adults"
                  label="Adultos"
                  ariaLabel="Miembros Adultos"
                  value={mAd}
                  onChange={setMAd}
                />
                <NumberInput
                  id="service-member-youth"
                  label="Jóvenes"
                  ariaLabel="Miembros Jóvenes"
                  value={mYo}
                  onChange={setMYo}
                />
                <NumberInput
                  id="service-member-children"
                  label="Niños"
                  ariaLabel="Miembros Niños"
                  value={mCh}
                  onChange={setMCh}
                />
              </div>
            </div>
            <div>
              <div className="text-[11px] font-semibold text-emerald-600 dark:text-emerald-400 uppercase tracking-wide mb-1.5">
                Personas Nuevas / Visitas
              </div>
              <div className="grid grid-cols-2 gap-2.5">
                <NumberInput
                  id="service-new-adults"
                  label="Adultos"
                  ariaLabel="Nuevos Adultos"
                  value={vAd}
                  onChange={setVAd}
                />
                <NumberInput
                  id="service-new-children"
                  label="Niños"
                  ariaLabel="Nuevos Niños"
                  value={vCh}
                  onChange={setVCh}
                />
              </div>
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
              Predicador / Notas (opcional)
            </label>
            <textarea
              rows={2}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Observaciones o tema predicado..."
              className="w-full px-3.5 py-2 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
            />
          </div>
        </div>

        <div className="flex justify-end gap-2 pt-2">
          <button
            onClick={onClose}
            className="px-4 py-2 rounded-xl text-sm font-medium text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
          >
            Cancelar
          </button>
          <button
            disabled={!finalName}
            onClick={() => {
              if (!finalName) return;
              onSave({
                id: initial?.id || generateId(),
                date: dateInputToLocalNoonMillis(dateInput),
                serviceName: finalName,
                memberAdultCount: Math.max(0, parseInt(mAd || '0', 10) || 0),
                memberYouthCount: Math.max(0, parseInt(mYo || '0', 10) || 0),
                memberChildCount: Math.max(0, parseInt(mCh || '0', 10) || 0),
                newVisitorAdultCount: Math.max(0, parseInt(vAd || '0', 10) || 0),
                newVisitorChildCount: Math.max(0, parseInt(vCh || '0', 10) || 0),
                notes: notes.trim(),
              });
            }}
            className="px-5 py-2 rounded-xl text-sm font-semibold bg-brand-500 text-white hover:bg-brand-600 disabled:opacity-40"
          >
            Guardar
          </button>
        </div>
      </div>
    </div>
  );
};

const NumberInput: React.FC<{
  id: string;
  label: string;
  ariaLabel?: string;
  value: string;
  onChange: (v: string) => void;
}> = ({ id, label, ariaLabel, value, onChange }) => (
  <div>
    <label htmlFor={id} className="block text-[11px] font-medium text-slate-500 dark:text-slate-400 mb-1">
      {label}
    </label>
    <input
      id={id}
      type="number"
      min={0}
      aria-label={ariaLabel || label}
      value={value}
      onChange={(e) => onChange(e.target.value.replace(/\D/g, ''))}
      placeholder="0"
      className="w-full px-3 py-2 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
    />
  </div>
);

export const AttendanceView: React.FC<{
  visit: Visit;
  visitors: Visitor[];
  presentVisitorIds: Set<string>;
  onUpdateVisit: (updated: Visit) => void;
  onToggleAttendance: (visitorId: string, isPresent: boolean) => void;
  onBack: () => void;
}> = ({ visit, visitors, presentVisitorIds, onUpdateVisit, onToggleAttendance, onBack }) => {
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState<'Todos' | 'Miembros' | 'Nuevos' | 'Presentes'>('Todos');
  const [zoomPhoto, setZoomPhoto] = useState<{ url: string; name: string } | null>(null);

  const updateCounts = (patch: Partial<Visit>) => {
    onUpdateVisit({
      ...visit,
      ...patch,
    });
  };

  const syncFromList = () => {
    const presentPeople = visitors.filter((p) => presentVisitorIds.has(p.id));
    onUpdateVisit({
      ...visit,
      memberAdultCount: presentPeople.filter((p) => p.esMiembro && !p.isChild).length,
      memberYouthCount: visit.memberYouthCount || 0,
      memberChildCount: presentPeople.filter((p) => p.esMiembro && p.isChild).length,
      newVisitorAdultCount: presentPeople.filter((p) => !p.esMiembro && !p.isChild).length,
      newVisitorChildCount: presentPeople.filter((p) => !p.esMiembro && p.isChild).length,
    });
  };

  const filteredPeople = useMemo(() => {
    return visitors.filter((p) => {
      const fOk =
        filter === 'Miembros'
          ? p.esMiembro
          : filter === 'Nuevos'
          ? !p.esMiembro
          : filter === 'Presentes'
          ? presentVisitorIds.has(p.id)
          : true;
      const q = query.trim().toLowerCase();
      const qOk = !q || p.name.toLowerCase().includes(q) || p.phoneNumber.includes(q);
      return fOk && qOk;
    });
  }, [visitors, filter, query, presentVisitorIds]);

  const total = totalAttendanceOf(visit);

  return (
    <div className="space-y-4 pb-10">
      <div className="flex items-center gap-3">
        <button
          onClick={onBack}
          aria-label="Volver a servicios"
          className="p-2 rounded-xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-800"
        >
          <ArrowLeft className="w-4 h-4" />
        </button>
        <div>
          <h2 className="text-base font-bold leading-tight">{visit.serviceName}</h2>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            {formatFriendlyDate(visit.date)}
          </p>
        </div>
      </div>

      {/* Banner en vivo */}
      <div className="rounded-2xl bg-brand-500 text-white p-4 flex items-center justify-between shadow-sm">
        <div>
          <div className="text-xs text-blue-100 font-medium">Asistencia Total</div>
          <div className="text-2xl font-extrabold">{total} personas</div>
        </div>
        <div className="flex gap-2 text-xs font-semibold">
          <span className="px-2.5 py-1 rounded-full bg-white/15">
            Miembros: {totalMembersOf(visit)}
          </span>
          <span className="px-2.5 py-1 rounded-full bg-emerald-400/25">
            Nuevos: {totalNewVisitorsOf(visit)}
          </span>
        </div>
      </div>

      {/* Conteos rápidos */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 space-y-3">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-bold">Conteos Rápidos</h3>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Ajusta con +/- o escribe la cifra directamente
            </p>
          </div>
          {presentVisitorIds.size > 0 && (
            <button
              onClick={syncFromList}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-brand-100 dark:bg-blue-950 text-brand-700 dark:text-blue-300 text-xs font-semibold hover:opacity-90"
            >
              <RefreshCw className="w-3.5 h-3.5" /> Usar lista ({presentVisitorIds.size})
            </button>
          )}
        </div>

        <div className="text-[11px] font-bold tracking-wider text-brand-500 uppercase pt-1">
          Miembros
        </div>
        <StepperRow
          label="Adultos"
          ariaPrefix="Miembros"
          value={visit.memberAdultCount}
          onChange={(v) => updateCounts({ memberAdultCount: v })}
        />
        <StepperRow
          label="Jóvenes"
          ariaPrefix="Miembros"
          value={visit.memberYouthCount || 0}
          onChange={(v) => updateCounts({ memberYouthCount: v })}
        />
        <StepperRow
          label="Niños"
          ariaPrefix="Miembros"
          value={visit.memberChildCount}
          onChange={(v) => updateCounts({ memberChildCount: v })}
        />

        <div className="border-t border-slate-100 dark:border-slate-800 pt-2 text-[11px] font-bold tracking-wider text-emerald-600 uppercase">
          Personas Nuevas / Visitas
        </div>
        <StepperRow
          label="Adultos"
          ariaPrefix="Nuevos"
          value={visit.newVisitorAdultCount}
          onChange={(v) => updateCounts({ newVisitorAdultCount: v })}
        />
        <StepperRow
          label="Niños"
          ariaPrefix="Nuevos"
          value={visit.newVisitorChildCount}
          onChange={(v) => updateCounts({ newVisitorChildCount: v })}
        />
      </div>

      {/* Pase de lista individual */}
      <div className="space-y-2.5 pt-1">
        <div className="flex items-center justify-between">
          <h3 className="text-sm font-bold">Pase de Lista Individual</h3>
          <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-slate-200/70 dark:bg-slate-800 text-slate-700 dark:text-slate-300">
            {presentVisitorIds.size} presentes
          </span>
        </div>

        <SearchBar
          value={query}
          onChange={setQuery}
          placeholder="Buscar miembro o visitante..."
        />

        <div className="flex gap-2 overflow-x-auto pb-1">
          {(['Todos', 'Miembros', 'Nuevos', 'Presentes'] as const).map((tab) => (
            <button
              key={tab}
              onClick={() => setFilter(tab)}
              className={`px-3 py-1.5 rounded-full text-xs font-semibold border whitespace-nowrap ${
                filter === tab
                  ? 'bg-brand-500 text-white border-brand-500'
                  : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300'
              }`}
            >
              {tab === 'Presentes' ? `Presentes (${presentVisitorIds.size})` : tab}
            </button>
          ))}
        </div>

        {filteredPeople.length === 0 ? (
          <EmptyState
            icon={<Users className="w-7 h-7" />}
            title="Sin personas para mostrar"
            subtitle="Agrega personas en las pestañas Nuevos o Miembros, o ajusta el filtro actual."
          />
        ) : (
          <div className="space-y-2">
            {filteredPeople.map((person) => {
              const present = presentVisitorIds.has(person.id);
              return (
                <div
                  key={person.id}
                  onClick={() => onToggleAttendance(person.id, !present)}
                  className={`p-3 rounded-2xl border flex items-center justify-between gap-3 cursor-pointer transition ${
                    present
                      ? 'bg-blue-50/70 dark:bg-blue-950/30 border-brand-500/40'
                      : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-800'
                  }`}
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <Avatar
                      name={person.name}
                      photoUrl={person.photoUrl}
                      sizeClass="w-10 h-10 text-xs"
                      onClick={() => {
                        if (person.photoUrl) {
                          setZoomPhoto({ url: person.photoUrl, name: person.name });
                        }
                      }}
                    />
                    <div className="min-w-0">
                      <div className="text-sm font-semibold truncate">{person.name}</div>
                      <div className="text-xs text-slate-500 dark:text-slate-400">
                        <span
                          className={
                            person.esMiembro
                              ? 'text-brand-500 dark:text-blue-400 font-medium'
                              : 'text-emerald-600 dark:text-emerald-400 font-medium'
                          }
                        >
                          {person.esMiembro ? 'Miembro' : 'Nueva visita'}
                        </span>
                        {person.isChild ? ' • Niño/a' : ''}
                      </div>
                    </div>
                  </div>

                  <div
                    className={`w-11 h-6 rounded-full p-0.5 transition flex items-center ${
                      present ? 'bg-brand-500 justify-end' : 'bg-slate-300 dark:bg-slate-700 justify-start'
                    }`}
                  >
                    <div className="w-5 h-5 rounded-full bg-white shadow-xs" />
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      <PhotoZoomModal
        photoUrl={zoomPhoto?.url || null}
        title={zoomPhoto?.name}
        onClose={() => setZoomPhoto(null)}
      />
    </div>
  );
};

const StepperRow: React.FC<{
  label: string;
  ariaPrefix: string;
  value: number;
  onChange: (next: number) => void;
}> = ({ label, ariaPrefix, value, onChange }) => {
  const fullLabel = `${ariaPrefix} ${label}`;
  return (
    <div className="flex items-center justify-between py-1">
      <span className="text-sm font-medium">{label}</span>
      <div className="flex items-center gap-2">
        <button
          type="button"
          aria-label={`Disminuir ${fullLabel}`}
          onClick={() => onChange(Math.max(0, value - 1))}
          disabled={value <= 0}
          className="w-8 h-8 rounded-xl bg-slate-100 dark:bg-slate-800 flex items-center justify-center disabled:opacity-40 hover:bg-slate-200 dark:hover:bg-slate-700"
        >
          <Minus className="w-4 h-4" />
        </button>
        <input
          type="number"
          min={0}
          aria-label={fullLabel}
          value={value}
          onChange={(e) => onChange(Math.max(0, parseInt(e.target.value || '0', 10) || 0))}
          className="w-16 text-center font-bold text-sm py-1.5 rounded-xl bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
        />
        <button
          type="button"
          aria-label={`Aumentar ${fullLabel}`}
          onClick={() => onChange(value + 1)}
          className="w-8 h-8 rounded-xl bg-brand-100 dark:bg-blue-950 text-brand-700 dark:text-blue-300 flex items-center justify-center hover:opacity-90"
        >
          <Plus className="w-4 h-4" />
        </button>
      </div>
    </div>
  );
};
