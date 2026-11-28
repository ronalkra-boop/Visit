import React, { useState } from 'react';
import { Search, X } from 'lucide-react';

export const BrandLogo: React.FC<{ className?: string }> = ({ className = 'w-10 h-10' }) => {
  const [imgFailed, setImgFailed] = useState(false);

  if (!imgFailed) {
    return (
      <img
        src="/logo_iglesia.png"
        alt="Logo Visits"
        onError={() => setImgFailed(true)}
        className={`${className} object-contain`}
      />
    );
  }

  // Respaldo vectorial integrado por si aún no se ha cargado el PNG en Google AI Studio
  return (
    <svg viewBox="0 0 120 120" className={className} fill="none" xmlns="http://www.w3.org/2000/svg">
      <path d="M12 62L54 22H68L106 58L98 64L61 30L24 62H12Z" fill="#0B63CE" />
      <path d="M68 64L92 42L112 62H101L92 52L78 64H68Z" fill="#004881" />
      <circle cx="58" cy="54" r="12" fill="#E0F2FE" />
      <path d="M18 94C42 84 62 98 104 88" stroke="#22C55E" strokeWidth="5" strokeLinecap="round" />
      <text x="60" y="82" textAnchor="middle" fill="#0F172A" fontSize="15" fontWeight="800">
        VISITS
      </text>
    </svg>
  );
};

const AVATAR_PALETTES = [
  'bg-blue-100 text-blue-700 dark:bg-blue-900/50 dark:text-blue-300',
  'bg-emerald-100 text-emerald-700 dark:bg-emerald-900/50 dark:text-emerald-300',
  'bg-violet-100 text-violet-700 dark:bg-violet-900/50 dark:text-violet-300',
  'bg-amber-100 text-amber-700 dark:bg-amber-900/50 dark:text-amber-300',
  'bg-teal-100 text-teal-700 dark:bg-teal-900/50 dark:text-teal-300',
  'bg-rose-100 text-rose-700 dark:bg-rose-900/50 dark:text-rose-300',
];

export const Avatar: React.FC<{
  name: string;
  photoUrl?: string | null;
  sizeClass?: string;
  onClick?: () => void;
}> = ({ name, photoUrl, sizeClass = 'w-11 h-11 text-sm', onClick }) => {
  const [broken, setBroken] = useState(false);
  const cleanPhoto = photoUrl && !photoUrl.startsWith('file://') && !photoUrl.startsWith('content://')
    ? photoUrl
    : null;

  const initials =
    name
      .trim()
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((part) => part[0]?.toUpperCase() || '')
      .join('') || '?';

  let hash = 0;
  for (let i = 0; i < name.length; i++) {
    hash = name.charCodeAt(i) + ((hash << 5) - hash);
  }
  const palette = AVATAR_PALETTES[Math.abs(hash) % AVATAR_PALETTES.length];

  return (
    <div
      onClick={cleanPhoto && !broken ? onClick : undefined}
      className={`${sizeClass} rounded-full shrink-0 overflow-hidden border border-slate-200 dark:border-slate-700 flex items-center justify-center font-bold select-none ${
        cleanPhoto && !broken
          ? 'bg-slate-100 dark:bg-slate-800 cursor-pointer'
          : palette
      }`}
    >
      {cleanPhoto && !broken ? (
        <img
          src={cleanPhoto}
          alt={name}
          onError={() => setBroken(true)}
          className="w-full h-full object-cover"
        />
      ) : (
        <span>{initials}</span>
      )}
    </div>
  );
};

export const PhotoZoomModal: React.FC<{
  photoUrl: string | null;
  title?: string;
  onClose: () => void;
}> = ({ photoUrl, title, onClose }) => {
  if (!photoUrl) return null;
  return (
    <div
      onClick={onClose}
      className="fixed inset-0 z-50 bg-black/80 backdrop-blur-sm flex items-center justify-center p-4"
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="bg-slate-900 rounded-2xl max-w-md w-full overflow-hidden border border-slate-700 shadow-2xl"
      >
        <div className="flex items-center justify-between px-4 py-3 border-b border-slate-800">
          <span className="text-white font-semibold truncate">{title || 'Fotografía'}</span>
          <button
            onClick={onClose}
            className="p-1.5 rounded-full text-slate-300 hover:bg-slate-800"
          >
            <X className="w-5 h-5" />
          </button>
        </div>
        <div className="aspect-square bg-black flex items-center justify-center">
          <img src={photoUrl} alt={title} className="max-h-full max-w-full object-contain" />
        </div>
      </div>
    </div>
  );
};

export const SearchBar: React.FC<{
  value: string;
  onChange: (val: string) => void;
  placeholder: string;
}> = ({ value, onChange, placeholder }) => (
  <div className="relative">
    <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
    <input
      type="text"
      value={value}
      onChange={(e) => onChange(e.target.value)}
      placeholder={placeholder}
      className="w-full pl-10 pr-9 py-2.5 text-sm rounded-xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 focus:outline-none focus:ring-2 focus:ring-brand-500/40 focus:border-brand-500 transition"
    />
    {value && (
      <button
        onClick={() => onChange('')}
        className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1 rounded-full text-slate-400 hover:text-slate-600 dark:hover:text-slate-200"
      >
        <X className="w-4 h-4" />
      </button>
    )}
  </div>
);

export const KpiCard: React.FC<{
  label: string;
  value: string | number;
  subtitle?: string;
  icon: React.ReactNode;
  accent?: 'blue' | 'emerald' | 'amber';
}> = ({ label, value, subtitle, icon, accent = 'blue' }) => {
  const badgeClasses =
    accent === 'emerald'
      ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-900/40 dark:text-emerald-300'
      : accent === 'amber'
      ? 'bg-amber-100 text-amber-700 dark:bg-amber-900/40 dark:text-amber-300'
      : 'bg-blue-100 text-brand-500 dark:bg-blue-900/40 dark:text-blue-300';

  return (
    <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-3.5 shadow-sm">
      <div className="flex items-center justify-between gap-2">
        <span className="text-xs font-medium text-slate-500 dark:text-slate-400 truncate">
          {label}
        </span>
        <div className={`w-8 h-8 rounded-xl flex items-center justify-center shrink-0 ${badgeClasses}`}>
          {icon}
        </div>
      </div>
      <div className="mt-2 text-2xl font-bold text-slate-900 dark:text-white">{value}</div>
      {subtitle && (
        <div className="mt-0.5 text-xs text-slate-500 dark:text-slate-400 truncate">
          {subtitle}
        </div>
      )}
    </div>
  );
};

export const EmptyState: React.FC<{
  icon: React.ReactNode;
  title: string;
  subtitle: string;
  action?: React.ReactNode;
}> = ({ icon, title, subtitle, action }) => (
  <div className="py-12 px-6 text-center flex flex-col items-center">
    <div className="w-16 h-16 rounded-full bg-brand-100/70 dark:bg-blue-950/60 text-brand-500 dark:text-blue-400 flex items-center justify-center mb-4">
      {icon}
    </div>
    <h3 className="text-base font-semibold text-slate-900 dark:text-white">{title}</h3>
    <p className="text-sm text-slate-500 dark:text-slate-400 max-w-xs mt-1">{subtitle}</p>
    {action && <div className="mt-5">{action}</div>}
  </div>
);
