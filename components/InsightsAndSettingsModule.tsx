import React, { useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  BarChart3,
  Download,
  Edit2,
  Eye,
  EyeOff,
  FileSpreadsheet,
  FileText,
  Heart,
  LogOut,
  MessageCircle,
  Phone,
  Plus,
  Shield,
  Trash2,
  TrendingDown,
  TrendingUp,
  Upload,
  UserPlus,
  Users,
} from 'lucide-react';
import {
  BackupData,
  ThemeMode,
  totalAttendanceOf,
  totalMembersOf,
  totalNewVisitorsOf,
  UserAccount,
  Visit,
  Visitor,
} from '../types';
import {
  daysSince,
  exportDirectoryCsvFile,
  exportVisitsCsvFile,
  formatBirthday,
  formatCompactDate,
  formatFriendlyDate,
  formatShortDate,
  openPrintableReport,
  openWhatsAppChat,
} from '../utils/helpers';
import {
  computeAttendanceComposition,
  getAgeGroupLabel,
  getVisitorAgeGroup,
} from '../utils/visitStats';
import { Avatar, EmptyState, KpiCard, PhotoZoomModal, SearchBar } from './SharedUI';

export const StatsView: React.FC<{
  visits: Visit[];
  churchName: string;
}> = ({ visits, churchName }) => {
  const [selectedCategory, setSelectedCategory] = useState('Todos');

  const categories = useMemo(() => {
    const distinct = Array.from(new Set(visits.map((v) => v.serviceName))).slice(0, 6);
    return ['Todos', ...distinct];
  }, [visits]);

  const filtered = useMemo(() => {
    return selectedCategory === 'Todos'
      ? visits
      : visits.filter((v) => v.serviceName.toLowerCase() === selectedCategory.toLowerCase());
  }, [visits, selectedCategory]);

  const {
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
  } = useMemo(() => computeAttendanceComposition(filtered), [filtered]);

  const { currentAvg, lastAvg, currentCount, lastCount, growth } = useMemo(() => {
    const now = new Date();
    const cm = now.getMonth();
    const cy = now.getFullYear();
    const prev = new Date(cy, cm - 1, 1);
    const lm = prev.getMonth();
    const ly = prev.getFullYear();

    const curList = filtered.filter((v) => {
      const d = new Date(v.date);
      return d.getMonth() === cm && d.getFullYear() === cy;
    });
    const prevList = filtered.filter((v) => {
      const d = new Date(v.date);
      return d.getMonth() === lm && d.getFullYear() === ly;
    });

    const cAvg = curList.length
      ? curList.reduce((s, v) => s + totalAttendanceOf(v), 0) / curList.length
      : 0;
    const lAvg = prevList.length
      ? prevList.reduce((s, v) => s + totalAttendanceOf(v), 0) / prevList.length
      : 0;
    const g = lAvg > 0 && curList.length > 0 ? Math.round(((cAvg - lAvg) / lAvg) * 100) : null;

    return {
      currentAvg: Math.round(cAvg),
      lastAvg: Math.round(lAvg),
      currentCount: curList.length,
      lastCount: prevList.length,
      growth: g,
    };
  }, [filtered]);

  const chartItems = useMemo(() => [...filtered].slice(0, 8).reverse(), [filtered]);
  const maxBar = Math.max(1, ...chartItems.map((v) => totalAttendanceOf(v)));

  if (visits.length === 0) {
    return (
      <EmptyState
        icon={<BarChart3 className="w-8 h-8" />}
        title="Sin estadísticas disponibles aún"
        subtitle="En cuanto registres tus primeros servicios podrás analizar tendencias, crecimiento mensual y composición."
      />
    );
  }

  return (
    <div className="space-y-4 pb-20">
      {categories.length > 2 && (
        <div className="flex gap-2 overflow-x-auto pb-1">
          {categories.map((cat) => (
            <button
              key={cat}
              onClick={() => setSelectedCategory(cat)}
              className={`px-3.5 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap border ${
                selectedCategory === cat
                  ? 'bg-brand-500 text-white border-brand-500'
                  : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>
      )}

      {/* Variación mensual */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 flex items-center justify-between gap-3">
        <div>
          <div className="text-xs font-semibold text-slate-500 dark:text-slate-400">
            Variación de promedio mensual
          </div>
          <div
            className={`text-3xl font-extrabold mt-1 ${
              growth === null
                ? 'text-brand-500'
                : growth >= 0
                ? 'text-emerald-600 dark:text-emerald-400'
                : 'text-rose-600 dark:text-rose-400'
            }`}
          >
            {growth === null ? 'Mes base' : growth >= 0 ? `+${growth}%` : `${growth}%`}
          </div>
          <div className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Este mes: {currentAvg} prom. ({currentCount} serv.) • Anterior: {lastAvg} ({lastCount}{' '}
            serv.)
          </div>
        </div>
        {growth !== null && (
          <div
            className={`w-12 h-12 rounded-full flex items-center justify-center shrink-0 ${
              growth >= 0
                ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300'
                : 'bg-rose-100 text-rose-700 dark:bg-rose-950 dark:text-rose-300'
            }`}
          >
            {growth >= 0 ? <TrendingUp className="w-6 h-6" /> : <TrendingDown className="w-6 h-6" />}
          </div>
        )}
      </div>

      {/* KPIs */}
      <div className="grid grid-cols-2 gap-3">
        <KpiCard
          label="Promedio / Servicio"
          value={avg}
          subtitle={`${filtered.length} servicios evaluados`}
          icon={<BarChart3 className="w-4 h-4" />}
        />
        <KpiCard
          label="Nuevas Visitas"
          value={totalNew}
          subtitle="Personas nuevas recibidas"
          icon={<UserPlus className="w-4 h-4" />}
          accent="emerald"
        />
      </div>

      {/* Gráfica Apilada */}
      {chartItems.length > 0 && (
        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h3 className="text-sm font-bold">Tendencia Reciente</h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Últimos {chartItems.length} servicios
              </p>
            </div>
            <div className="flex items-center gap-3 text-xs text-slate-500">
              <span className="inline-flex items-center gap-1.5">
                <span className="w-2.5 h-2.5 rounded-full bg-brand-500" /> Miembros
              </span>
              <span className="inline-flex items-center gap-1.5">
                <span className="w-2.5 h-2.5 rounded-full bg-emerald-500" /> Nuevos
              </span>
            </div>
          </div>

          <div className="h-44 flex items-end justify-between gap-2 pt-4 border-b border-slate-200 dark:border-slate-800">
            {chartItems.map((v) => {
              const tot = totalAttendanceOf(v);
              const pctHeight = Math.max(8, Math.round((tot / maxBar) * 100));
              const newPct = tot > 0 ? Math.round((totalNewVisitorsOf(v) / tot) * 100) : 0;

              return (
                <div key={v.id} className="flex-1 flex flex-col items-center h-full justify-end">
                  <span className="text-[11px] font-bold mb-1">{tot}</span>
                  <div
                    style={{ height: `${pctHeight}%` }}
                    className="w-full max-w-[34px] rounded-t-lg overflow-hidden flex flex-col bg-brand-500"
                  >
                    {newPct > 0 && (
                      <div style={{ height: `${newPct}%` }} className="w-full bg-emerald-500" />
                    )}
                    <div className="flex-1 w-full bg-brand-500" />
                  </div>
                </div>
              );
            })}
          </div>
          <div className="flex justify-between gap-2 pt-1.5">
            {chartItems.map((v) => (
              <div
                key={v.id}
                className="flex-1 text-center text-[10px] text-slate-500 dark:text-slate-400 truncate"
              >
                {formatCompactDate(v.date)}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Composición */}
      {totalAll > 0 && (
        <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 space-y-3">
          <h3 className="text-sm font-bold">Composición de Asistencia</h3>
          <ProportionBar
            left={`Miembros (${totalMembers})`}
            right={`Nuevos (${totalNew})`}
            pct={membersPct}
            barClass="bg-brand-500"
            trackClass="bg-emerald-200 dark:bg-emerald-950"
          />
          <div className="space-y-1.5">
            <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-1 text-xs font-medium">
              <span className="inline-flex items-center gap-1.5">
                <span className="w-2 h-2 rounded-full bg-slate-700 dark:bg-slate-300" />
                Adultos ({totalAdults})
              </span>
              <span className="inline-flex items-center gap-1.5 text-indigo-600 dark:text-indigo-400">
                <span className="w-2 h-2 rounded-full bg-indigo-500" />
                Jóvenes ({totalYouth})
              </span>
              <span className="inline-flex items-center gap-1.5 text-slate-500 dark:text-slate-400">
                <span className="w-2 h-2 rounded-full bg-slate-300 dark:bg-slate-600" />
                Niños ({totalChildren})
              </span>
            </div>
            <div className="w-full h-2 rounded-full overflow-hidden flex bg-slate-200 dark:bg-slate-800">
              {adultPct > 0 && (
                <div
                  style={{ width: `${adultPct}%` }}
                  className="h-full bg-slate-700 dark:bg-slate-300"
                />
              )}
              {youthPct > 0 && (
                <div style={{ width: `${youthPct}%` }} className="h-full bg-indigo-500" />
              )}
              {childPct > 0 && (
                <div
                  style={{ width: `${childPct}%` }}
                  className="h-full bg-slate-300 dark:bg-slate-600"
                />
              )}
            </div>
          </div>
        </div>
      )}

      {/* Historial resumido */}
      <div className="space-y-2">
        <div className="flex items-center justify-between">
          <h3 className="text-sm font-bold">Detalle por Servicio</h3>
          <button
            onClick={() => printVisitsPdf(churchName, filtered)}
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-brand-500 hover:underline"
          >
            <FileText className="w-3.5 h-3.5" /> Imprimir / PDF
          </button>
        </div>
        {filtered.map((v) => (
          <div
            key={v.id}
            className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-3.5 flex items-center justify-between"
          >
            <div className="min-w-0">
              <div className="text-sm font-semibold truncate">{v.serviceName}</div>
              <div className="text-xs text-slate-500 dark:text-slate-400">
                {formatFriendlyDate(v.date)} • {totalMembersOf(v)} M / {totalNewVisitorsOf(v)} N
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-full text-xs font-bold bg-brand-100 dark:bg-blue-950 text-brand-700 dark:text-blue-300">
              {totalAttendanceOf(v)}
            </span>
          </div>
        ))}
      </div>
    </div>
  );
};

const ProportionBar: React.FC<{
  left: string;
  right: string;
  pct: number;
  barClass: string;
  trackClass: string;
}> = ({ left, right, pct, barClass, trackClass }) => (
  <div className="space-y-1">
    <div className="flex justify-between text-xs font-medium">
      <span>{left}</span>
      <span className="text-slate-500 dark:text-slate-400">{right}</span>
    </div>
    <div className={`w-full h-2 rounded-full overflow-hidden ${trackClass}`}>
      <div style={{ width: `${pct}%` }} className={`h-full rounded-full ${barClass}`} />
    </div>
  </div>
);

export interface AbsentRow {
  visitor: Visitor;
  lastVisitDate: number | null;
}

export const PastoralView: React.FC<{
  absentRows: AbsentRow[];
  churchName: string;
  countryCode: string;
  onSelectMember: (v: Visitor) => void;
  onBack: () => void;
}> = ({ absentRows, churchName, countryCode, onSelectMember, onBack }) => {
  const [daysFilter, setDaysFilter] = useState<14 | 30 | 60 | 0>(14);
  const [query, setQuery] = useState('');
  const [zoomPhoto, setZoomPhoto] = useState<{ url: string; name: string } | null>(null);

  const filtered = useMemo(() => {
    const cutoff = Date.now() - daysFilter * 24 * 60 * 60 * 1000;
    return absentRows.filter((row) => {
      const matchDays =
        daysFilter === 0
          ? row.lastVisitDate === null
          : row.lastVisitDate === null || row.lastVisitDate < cutoff;
      const q = query.trim().toLowerCase();
      const matchQuery =
        !q || row.visitor.name.toLowerCase().includes(q) || row.visitor.phoneNumber.includes(q);
      return matchDays && matchQuery;
    });
  }, [absentRows, daysFilter, query]);

  return (
    <div className="space-y-4 pb-12">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <button
            onClick={onBack}
            className="p-2 rounded-xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <h2 className="text-base font-bold">Cuidado Pastoral</h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              {filtered.length} miembros por contactar
            </p>
          </div>
        </div>

        {filtered.length > 0 && (
          <button
            onClick={() => printPastoralPdf(churchName, filtered)}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-brand-100 dark:bg-blue-950 text-brand-700 dark:text-blue-300 text-xs font-semibold"
          >
            <FileText className="w-3.5 h-3.5" /> PDF
          </button>
        )}
      </div>

      <SearchBar
        value={query}
        onChange={setQuery}
        placeholder="Buscar miembro por nombre o teléfono..."
      />

      <div className="flex gap-2 overflow-x-auto pb-1">
        {(
          [
            { id: 14, label: '+14 días' },
            { id: 30, label: '+30 días' },
            { id: 60, label: '+60 días' },
            { id: 0, label: 'Sin asistencias' },
          ] as const
        ).map((item) => (
          <button
            key={item.id}
            onClick={() => setDaysFilter(item.id)}
            className={`px-3.5 py-1.5 rounded-full text-xs font-semibold border whitespace-nowrap ${
              daysFilter === item.id
                ? 'bg-brand-500 text-white border-brand-500'
                : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300'
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {filtered.length === 0 ? (
        <EmptyState
          icon={<Heart className="w-8 h-8" />}
          title="¡Seguimiento pastoral al día!"
          subtitle="No hay miembros pendientes de contacto bajo este filtro."
        />
      ) : (
        <div className="space-y-2.5">
          {filtered.map(({ visitor, lastVisitDate }) => (
            <div
              key={visitor.id}
              onClick={() => onSelectMember(visitor)}
              className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-3.5 flex items-center justify-between gap-3 cursor-pointer hover:border-brand-500/40"
            >
              <div className="flex items-center gap-3 min-w-0">
                <Avatar
                  name={visitor.name}
                  photoUrl={visitor.photoUrl}
                  onClick={() => {
                    if (visitor.photoUrl) setZoomPhoto({ url: visitor.photoUrl, name: visitor.name });
                  }}
                />
                <div className="min-w-0">
                  <div className="text-sm font-semibold truncate">{visitor.name}</div>
                  <div className="text-xs text-slate-500 dark:text-slate-400">
                    {lastVisitDate
                      ? `Última vez: ${formatShortDate(lastVisitDate)}`
                      : 'Sin pase nominal'}
                  </div>
                  <span className="inline-block mt-1 px-2 py-0.5 rounded-full text-[11px] font-semibold bg-rose-100 text-rose-700 dark:bg-rose-950 dark:text-rose-300">
                    {lastVisitDate ? `Hace ${daysSince(lastVisitDate)} días` : 'Sin asistencias'}
                  </span>
                </div>
              </div>

              {visitor.phoneNumber && (
                <div className="flex items-center gap-2" onClick={(e) => e.stopPropagation()}>
                  <a
                    href={`tel:${visitor.phoneNumber.replace(/[^\d+]/g, '')}`}
                    className="w-9 h-9 rounded-full bg-blue-100 dark:bg-slate-800 text-brand-500 flex items-center justify-center"
                  >
                    <Phone className="w-4 h-4" />
                  </a>
                  <button
                    onClick={() =>
                      openWhatsAppChat(
                        visitor.phoneNumber,
                        `Hola ${visitor.name} 👋, te saludamos con aprecio de ${churchName}. Te hemos extrañado en los últimos servicios y queríamos saber cómo estás. ¡Esperamos verte pronto! Bendiciones. 🙏✨`,
                        countryCode
                      )
                    }
                    className="w-9 h-9 rounded-full bg-emerald-600 text-white flex items-center justify-center hover:bg-emerald-700"
                  >
                    <MessageCircle className="w-4 h-4" />
                  </button>
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      <PhotoZoomModal
        photoUrl={zoomPhoto?.url || null}
        title={zoomPhoto?.name}
        onClose={() => setZoomPhoto(null)}
      />
    </div>
  );
};

export const SettingsView: React.FC<{
  currentUser: UserAccount;
  users: UserAccount[];
  churchName: string;
  countryCode: string;
  themeMode: ThemeMode;
  absentCount: number;
  visits: Visit[];
  visitors: Visitor[];
  onUpdateIdentity: (churchName: string, countryCode: string) => void;
  onUpdateTheme: (mode: ThemeMode) => void;
  onOpenPastoral: () => void;
  onCreateUser: (username: string, password: string, isAdmin: boolean) => Promise<boolean>;
  onDeleteUser: (username: string) => void;
  onExportBackup: () => void;
  onImportBackup: (backup: BackupData) => Promise<void>;
  onLogout: () => void;
}> = ({
  currentUser,
  users,
  churchName,
  countryCode,
  themeMode,
  absentCount,
  visits,
  visitors,
  onUpdateIdentity,
  onUpdateTheme,
  onOpenPastoral,
  onCreateUser,
  onDeleteUser,
  onExportBackup,
  onImportBackup,
  onLogout,
}) => {
  const restoreInputRef = useRef<HTMLInputElement | null>(null);
  const [editingPrefs, setEditingPrefs] = useState(false);
  const [nameInput, setNameInput] = useState(churchName);
  const [codeInput, setCodeInput] = useState(countryCode);

  const [showNewUser, setShowNewUser] = useState(false);
  const [newUsername, setNewUsername] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [showPass, setShowPass] = useState(false);
  const [newIsAdmin, setNewIsAdmin] = useState(false);
  const [statusToast, setStatusToast] = useState('');

  const notify = (msg: string) => {
    setStatusToast(msg);
    setTimeout(() => setStatusToast(''), 3500);
  };

  const handleRestoreFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const text = await file.text();
      const parsed = JSON.parse(text) as BackupData;
      await onImportBackup(parsed);
      notify(
        `Respaldo restaurado: ${parsed.visits?.length || 0} servicios y ${
          parsed.visitors?.length || 0
        } personas.`
      );
    } catch {
      notify('El archivo seleccionado no es un respaldo JSON válido.');
    }
  };

  return (
    <div className="space-y-4 pb-24">
      {statusToast && (
        <div className="p-3 rounded-xl bg-emerald-600 text-white text-xs font-semibold shadow-sm">
          {statusToast}
        </div>
      )}

      {/* Cuidado pastoral */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 space-y-3">
        <div>
          <h3 className="text-sm font-bold">Cuidado Pastoral</h3>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Identifica y contacta a los miembros ausentes en los últimos 14 días.
          </p>
        </div>
        <button
          onClick={onOpenPastoral}
          className="w-full py-2.5 px-4 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold inline-flex items-center justify-center gap-2"
        >
          <Heart className="w-4 h-4" />
          {absentCount > 0
            ? `Ver Miembros Ausentes (${absentCount} pendientes)`
            : 'Abrir Cuidado Pastoral'}
        </button>
      </div>

      {/* Reportes */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 space-y-3">
        <div>
          <h3 className="text-sm font-bold">Informes y Documentos Oficiales</h3>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Genera reportes PDF con membrete listos para imprimir o archivos Excel (CSV).
          </p>
        </div>

        <div className="grid grid-cols-2 gap-2">
          <button
            onClick={() => printVisitsPdf(churchName, visits)}
            className="py-2.5 px-3 rounded-xl bg-brand-500 hover:bg-brand-600 text-white text-xs font-semibold inline-flex items-center justify-center gap-1.5"
          >
            <FileText className="w-4 h-4" /> PDF Asistencia
          </button>
          <button
            onClick={() =>
              printDirectoryPdf(
                churchName,
                visitors.filter((v) => v.esMiembro),
                'DIRECTORIO DE MIEMBROS'
              )
            }
            className="py-2.5 px-3 rounded-xl bg-brand-100 dark:bg-blue-950 text-brand-700 dark:text-blue-300 text-xs font-semibold inline-flex items-center justify-center gap-1.5"
          >
            <Users className="w-4 h-4" /> PDF Miembros
          </button>
        </div>

        <button
          onClick={() =>
            printDirectoryPdf(
              churchName,
              visitors.filter((v) => !v.esMiembro),
              'DIRECTORIO DE NUEVAS VISITAS'
            )
          }
          className="w-full py-2.5 px-3 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs font-semibold inline-flex items-center justify-center gap-1.5"
        >
          <UserPlus className="w-4 h-4" /> PDF Directorio de Nuevas Visitas
        </button>

        <div className="grid grid-cols-2 gap-2 pt-1">
          <button
            onClick={() => exportVisitsCsvFile(visits)}
            className="py-2 px-3 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold inline-flex items-center justify-center gap-1.5 hover:bg-slate-50 dark:hover:bg-slate-800"
          >
            <FileSpreadsheet className="w-4 h-4 text-emerald-600" /> Excel Servicios
          </button>
          <button
            onClick={() => exportDirectoryCsvFile(visitors)}
            className="py-2 px-3 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold inline-flex items-center justify-center gap-1.5 hover:bg-slate-50 dark:hover:bg-slate-800"
          >
            <FileSpreadsheet className="w-4 h-4 text-emerald-600" /> Excel Personas
          </button>
        </div>
      </div>

      {/* Identidad y Tema */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 space-y-3">
        <div className="flex items-center justify-between">
          <div>
            <h3 className="text-sm font-bold">{churchName}</h3>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Prefijo WhatsApp: {countryCode}
            </p>
          </div>
          <button
            onClick={() => {
              setNameInput(churchName);
              setCodeInput(countryCode);
              setEditingPrefs(!editingPrefs);
            }}
            className="px-3 py-1.5 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs font-semibold inline-flex items-center gap-1.5"
          >
            <Edit2 className="w-3.5 h-3.5" /> Editar
          </button>
        </div>

        {editingPrefs && (
          <div className="pt-2 border-t border-slate-100 dark:border-slate-800 space-y-2.5">
            <input
              type="text"
              value={nameInput}
              onChange={(e) => setNameInput(e.target.value)}
              placeholder="Nombre de la iglesia"
              className="w-full px-3 py-2 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
            />
            <input
              type="text"
              value={codeInput}
              onChange={(e) => setCodeInput(e.target.value)}
              placeholder="Prefijo WhatsApp (+57)"
              className="w-full px-3 py-2 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
            />
            <button
              onClick={() => {
                onUpdateIdentity(nameInput, codeInput);
                setEditingPrefs(false);
                notify('Identidad actualizada.');
              }}
              className="px-4 py-2 rounded-xl bg-brand-500 text-white text-xs font-semibold"
            >
              Guardar cambios
            </button>
          </div>
        )}

        <div className="pt-2 border-t border-slate-100 dark:border-slate-800">
          <div className="text-[11px] font-bold text-slate-500 uppercase mb-2">Apariencia</div>
          <div className="grid grid-cols-3 gap-2">
            {(
              [
                { id: 'light', label: 'Claro' },
                { id: 'dark', label: 'Oscuro' },
                { id: 'system', label: 'Sistema' },
              ] as const
            ).map((opt) => (
              <button
                key={opt.id}
                onClick={() => onUpdateTheme(opt.id)}
                className={`py-2 rounded-xl text-xs font-semibold border ${
                  themeMode === opt.id
                    ? 'bg-brand-500 text-white border-brand-500'
                    : 'bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700'
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Gestión de Equipo y Backups (Solo Admin) */}
      {currentUser.isAdmin && (
        <>
          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 space-y-3">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-sm font-bold">Equipo y Usuarios</h3>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Sincronizados con la aplicación móvil
                </p>
              </div>
              <Shield className="w-4 h-4 text-brand-500" />
            </div>

            <div className="space-y-2">
              {users.map((u) => {
                const isSelf = u.username.toLowerCase() === currentUser.username.toLowerCase();
                return (
                  <div
                    key={u.username}
                    className="flex items-center justify-between py-1.5 px-2.5 rounded-xl bg-slate-50 dark:bg-slate-800/50"
                  >
                    <div>
                      <div className="text-xs font-semibold">
                        {u.username} {isSelf ? '(Tú)' : ''}
                      </div>
                      <div className="text-[11px] text-slate-500">
                        {u.isAdmin ? 'Administrador' : 'Equipo / Registrador'}
                      </div>
                    </div>
                    {!isSelf && (
                      <button
                        onClick={() => onDeleteUser(u.username)}
                        className="p-1.5 rounded-lg text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/40"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    )}
                  </div>
                );
              })}
            </div>

            {showNewUser ? (
              <div className="p-3 rounded-xl border border-slate-200 dark:border-slate-700 space-y-2.5">
                <input
                  type="text"
                  value={newUsername}
                  onChange={(e) => setNewUsername(e.target.value)}
                  placeholder="Nombre de usuario"
                  className="w-full px-3 py-2 rounded-xl text-xs bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
                />
                <div className="relative">
                  <input
                    type={showPass ? 'text' : 'password'}
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    placeholder="Contraseña (mín. 4 caracteres)"
                    className="w-full px-3 py-2 pr-9 rounded-xl text-xs bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPass(!showPass)}
                    className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400"
                  >
                    {showPass ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                  </button>
                </div>
                <label className="flex items-center gap-2 text-xs">
                  <input
                    type="checkbox"
                    checked={newIsAdmin}
                    onChange={(e) => setNewIsAdmin(e.target.checked)}
                  />
                  <span>Conceder permisos de Administrador</span>
                </label>
                <div className="flex justify-end gap-2">
                  <button
                    onClick={() => setShowNewUser(false)}
                    className="px-3 py-1.5 text-xs text-slate-500"
                  >
                    Cancelar
                  </button>
                  <button
                    disabled={!newUsername.trim() || newPassword.length < 4}
                    onClick={async () => {
                      const ok = await onCreateUser(newUsername.trim(), newPassword, newIsAdmin);
                      if (ok) {
                        setNewUsername('');
                        setNewPassword('');
                        setNewIsAdmin(false);
                        setShowNewUser(false);
                        notify('Usuario creado y sincronizado.');
                      } else {
                        notify('Ese nombre de usuario ya existe.');
                      }
                    }}
                    className="px-3.5 py-1.5 rounded-xl bg-brand-500 text-white text-xs font-semibold disabled:opacity-40"
                  >
                    Crear
                  </button>
                </div>
              </div>
            ) : (
              <button
                onClick={() => setShowNewUser(true)}
                className="w-full py-2.5 rounded-xl bg-brand-500 hover:bg-brand-600 text-white text-xs font-semibold inline-flex items-center justify-center gap-1.5"
              >
                <Plus className="w-4 h-4" /> Agregar Miembro del Equipo
              </button>
            )}
          </div>

          <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 space-y-3">
            <div>
              <h3 className="text-sm font-bold">Copia de Seguridad (JSON)</h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                100 % compatible con los respaldos de la app Android.
              </p>
            </div>
            <input
              ref={restoreInputRef}
              type="file"
              accept="application/json,.json"
              onChange={handleRestoreFile}
              className="hidden"
            />
            <div className="grid grid-cols-2 gap-2">
              <button
                onClick={onExportBackup}
                className="py-2.5 px-3 rounded-xl bg-brand-500 text-white text-xs font-semibold inline-flex items-center justify-center gap-1.5"
              >
                <Download className="w-4 h-4" /> Respaldar JSON
              </button>
              <button
                onClick={() => restoreInputRef.current?.click()}
                className="py-2.5 px-3 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold inline-flex items-center justify-center gap-1.5"
              >
                <Upload className="w-4 h-4" /> Restaurar JSON
              </button>
            </div>
          </div>
        </>
      )}

      {/* Cerrar sesión */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 flex items-center justify-between">
        <div>
          <div className="text-xs text-slate-500">Sesión iniciada como</div>
          <div className="text-sm font-bold">
            {currentUser.username} ({currentUser.isAdmin ? 'Admin' : 'Equipo'})
          </div>
        </div>
        <button
          onClick={onLogout}
          className="px-3.5 py-2 rounded-xl border border-rose-300 dark:border-rose-800 text-rose-600 dark:text-rose-400 text-xs font-semibold inline-flex items-center gap-1.5 hover:bg-rose-50 dark:hover:bg-rose-950/30"
        >
          <LogOut className="w-4 h-4" /> Salir
        </button>
      </div>
    </div>
  );
};

function printVisitsPdf(churchName: string, visits: Visit[]): void {
  const sorted = [...visits].sort((a, b) => b.date - a.date);
  const sumM = sorted.reduce((s, v) => s + totalMembersOf(v), 0);
  const sumN = sorted.reduce((s, v) => s + totalNewVisitorsOf(v), 0);
  const sumT = sumM + sumN;
  const rows = sorted
    .map(
      (v) => `<tr>
      <td>${formatShortDate(v.date)}</td>
      <td>${v.serviceName}</td>
      <td>${totalMembersOf(v)} (${v.memberAdultCount}A / ${v.memberYouthCount || 0}J / ${v.memberChildCount}N)</td>
      <td>${totalNewVisitorsOf(v)} (${v.newVisitorAdultCount}A / ${v.newVisitorYouthCount || 0}J / ${v.newVisitorChildCount}N)</td>
      <td><strong>${totalAttendanceOf(v)}</strong></td>
    </tr>`
    )
    .join('');

  const html = `<table>
    <thead><tr><th>Fecha</th><th>Servicio</th><th>Miembros</th><th>Nuevos</th><th>Total</th></tr></thead>
    <tbody>
      ${rows}
      <tr>
        <td colspan="2"><strong>TOTAL ACUMULADO (${sorted.length} servicios)</strong></td>
        <td><strong>${sumM}</strong></td>
        <td><strong>${sumN}</strong></td>
        <td><strong>${sumT}</strong></td>
      </tr>
    </tbody>
  </table>`;
  openPrintableReport(
    'REPORTE EJECUTIVO DE ASISTENCIA',
    churchName,
    `Servicios incluidos: ${sorted.length}`,
    html
  );
}

function printDirectoryPdf(churchName: string, list: Visitor[], title: string): void {
  const sorted = [...list].sort((a, b) => a.name.localeCompare(b.name, 'es'));
  const rows = sorted
    .map(
      (p) => `<tr>
      <td>${p.name}</td>
      <td>${p.phoneNumber || '-'}</td>
      <td>${p.birthday ? formatBirthday(p.birthday) : '-'}</td>
      <td>${getAgeGroupLabel(getVisitorAgeGroup(p))}</td>
      <td>${p.isChristian ? 'Sí' : 'No'}</td>
    </tr>`
    )
    .join('');
  const html = `<table>
    <thead><tr><th>Nombre Completo</th><th>Teléfono</th><th>Cumpleaños</th><th>Categoría</th><th>Cristiano</th></tr></thead>
    <tbody>${rows}</tbody>
  </table>`;
  openPrintableReport(title, churchName, `Total registrados: ${sorted.length}`, html);
}

function printPastoralPdf(churchName: string, list: AbsentRow[]): void {
  const rows = list
    .map(
      ({ visitor, lastVisitDate }) => `<tr>
      <td>${visitor.name}</td>
      <td>${visitor.phoneNumber || '-'}</td>
      <td>${lastVisitDate ? formatShortDate(lastVisitDate) : 'Sin registro'}</td>
      <td>${lastVisitDate ? `Hace ${daysSince(lastVisitDate)} días` : 'Pendiente'}</td>
    </tr>`
    )
    .join('');
  const html = `<table>
    <thead><tr><th>Miembro</th><th>Teléfono</th><th>Última Asistencia</th><th>Estado</th></tr></thead>
    <tbody>${rows}</tbody>
  </table>`;
  openPrintableReport(
    'REPORTE DE CUIDADO PASTORAL',
    churchName,
    `Miembros por contactar: ${list.length}`,
    html
  );
}
