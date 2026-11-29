import React from 'react';
import { ArrowRight, BellRing, CheckCircle2, Link2, UserPlus } from 'lucide-react';
import { Visit } from '../types';
import { formatFriendlyDate } from '../utils/helpers';
import { formatPendingBreakdown, PendingNewVisitorsSummary } from '../utils/visitStats';

export const PendingNewVisitorsModal: React.FC<{
  visit: Visit;
  pending: PendingNewVisitorsSummary;
  autoLinkedNames?: string[];
  existingUnlinkedCount?: number;
  onGoToNuevos: () => void;
  onKeepAlarmHere: () => void;
}> = ({
  visit,
  pending,
  autoLinkedNames = [],
  existingUnlinkedCount = 0,
  onGoToNuevos,
  onKeepAlarmHere,
}) => {
  const singular = pending.missingTotal === 1;

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="pending-redirect-title"
      className="fixed inset-0 z-50 bg-black/70 backdrop-blur-xs flex items-center justify-center p-4"
    >
      <div className="bg-white dark:bg-slate-900 rounded-2xl max-w-md w-full border border-rose-200 dark:border-rose-900/60 shadow-2xl overflow-hidden">
        {/* Encabezado de Alarma */}
        <div className="bg-rose-50 dark:bg-rose-950/40 border-b border-rose-200 dark:border-rose-900/50 p-4 flex items-start gap-3">
          <div className="w-10 h-10 rounded-xl bg-rose-600 text-white flex items-center justify-center shrink-0 shadow-xs">
            <BellRing className="w-5 h-5" />
          </div>
          <div className="min-w-0">
            <div className="text-[11px] font-bold uppercase tracking-wider text-rose-700 dark:text-rose-300">
              Alarma de Registro Obligatorio
            </div>
            <h3
              id="pending-redirect-title"
              className="text-base font-bold text-slate-900 dark:text-white leading-snug"
            >
              {singular
                ? 'Falta 1 visita nueva por registrar'
                : `Faltan ${pending.missingTotal} visitas nuevas por registrar`}
            </h3>
            <p className="text-xs text-slate-600 dark:text-slate-300 mt-0.5">
              {visit.serviceName} • {formatFriendlyDate(visit.date)}
            </p>
            <p className="text-xs font-semibold text-rose-700 dark:text-rose-300 mt-1">
              Pendientes: {formatPendingBreakdown(pending)}
            </p>
          </div>
        </div>

        {/* Cuerpo explicativo — sin formulario reducido */}
        <div className="p-4 space-y-3">
          {autoLinkedNames.length > 0 && (
            <div className="p-2.5 rounded-xl bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-200 dark:border-emerald-800 text-xs text-emerald-800 dark:text-emerald-200 flex items-start gap-2">
              <CheckCircle2 className="w-4 h-4 text-emerald-600 dark:text-emerald-400 shrink-0 mt-0.5" />
              <span>
                Ya se {autoLinkedNames.length === 1 ? 'vinculó' : 'vincularon'} automáticamente{' '}
                <strong>{autoLinkedNames.join(', ')}</strong> (registrados hoy en Nuevos).
              </span>
            </div>
          )}

          <div className="p-3.5 rounded-xl bg-slate-50 dark:bg-slate-800/60 border border-slate-200 dark:border-slate-700 space-y-2">
            <p className="text-sm font-semibold text-slate-900 dark:text-white leading-snug">
              Dirígete a crear a {singular ? 'esta persona nueva' : 'estas personas nuevas'} en la
              pestaña Nuevos.
            </p>
            <p className="text-xs text-slate-600 dark:text-slate-300 leading-relaxed">
              Los registros de visitas nuevas deben completarse con su ficha completa en{' '}
              <strong>Nuevos</strong>. La alarma permanecerá activa hasta completar o enlazar{' '}
              {singular ? 'el registro pendiente' : 'todos los registros pendientes'}.
            </p>
          </div>

          {existingUnlinkedCount > 0 && (
            <div className="p-3 rounded-xl bg-brand-50/70 dark:bg-blue-950/35 border border-brand-500/30 text-xs text-brand-800 dark:text-blue-200 flex items-start gap-2">
              <Link2 className="w-4 h-4 text-brand-500 shrink-0 mt-0.5" />
              <span>
                ¿Ya {singular ? 'la registraste' : 'los registraste'} antes del conteo? En{' '}
                <strong>Nuevos</strong> podrás tocar <strong>“Enlazar y anular alarma”</strong>{' '}
                directamente en su tarjeta sin duplicar registros.
              </span>
            </div>
          )}
        </div>

        {/* Acciones: 1 toque hacia Nuevos */}
        <div className="p-4 border-t border-slate-100 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-900 flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-2">
          <button
            type="button"
            onClick={onKeepAlarmHere}
            className="px-3.5 py-2.5 rounded-xl text-xs font-semibold text-slate-600 dark:text-slate-300 hover:bg-slate-200/70 dark:hover:bg-slate-800 order-2 sm:order-1"
          >
            Mantener alarma
          </button>
          <button
            type="button"
            onClick={onGoToNuevos}
            className="inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl text-xs font-bold bg-rose-600 hover:bg-rose-700 text-white shadow-sm transition order-1 sm:order-2"
          >
            <UserPlus className="w-4 h-4" />
            Ir a la pestaña Nuevos
            <ArrowRight className="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>
  );
};
