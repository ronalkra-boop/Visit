import React, { useEffect, useMemo, useState } from 'react';
import {
  BarChart3,
  Church,
  Eye,
  EyeOff,
  Heart,
  Lock,
  Monitor,
  Settings,
  Smartphone,
  User,
  UserPlus,
  Users,
  Wifi,
  WifiOff,
} from 'lucide-react';
import {
  Attendance,
  BackupData,
  MainTab,
  ThemeMode,
  UserAccount,
  Visit,
  Visitor,
} from './types';
import {
  deleteUserFromCloud,
  deleteVisitFromCloud,
  deleteVisitorFromCloud,
  restoreBackupToCloud,
  saveUserToCloud,
  saveVisitToCloud,
  saveVisitorToCloud,
  setAttendanceInCloud,
  subscribeToChurchData,
} from './services/firebase';
import { hashPassword, isPasswordHashed, verifyPassword } from './utils/security';
import { BrandLogo } from './components/SharedUI';
import { AttendanceView, ServicesView } from './components/ServicesModule';
import { DirectoryView, ProfileView } from './components/DirectoryModule';
import {
  AbsentRow,
  PastoralView,
  SettingsView,
  StatsView,
} from './components/InsightsAndSettingsModule';

const STORAGE_KEYS = {
  loggedUser: 'visits_logged_username',
  localUsers: 'visits_local_users_cache',
  churchName: 'visits_church_name',
  countryCode: 'visits_country_code',
  themeMode: 'visits_theme_mode',
  previewMode: 'visits_preview_frame',
};

export default function App() {
  const [visits, setVisits] = useState<Visit[]>([]);
  const [visitors, setVisitors] = useState<Visitor[]>([]);
  const [attendance, setAttendance] = useState<Attendance[]>([]);
  const [cloudUsers, setCloudUsers] = useState<UserAccount[]>([]);
  const [localUsers, setLocalUsers] = useState<UserAccount[]>(() => {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_KEYS.localUsers) || '[]');
    } catch {
      return [];
    }
  });

  const [cloudOnline, setCloudOnline] = useState(true);
  const [churchName, setChurchName] = useState(
    () => localStorage.getItem(STORAGE_KEYS.churchName) || 'Ministerio de Recepción'
  );
  const [countryCode, setCountryCode] = useState(
    () => localStorage.getItem(STORAGE_KEYS.countryCode) || '+57'
  );
  const [themeMode, setThemeMode] = useState<ThemeMode>(
    () => (localStorage.getItem(STORAGE_KEYS.themeMode) as ThemeMode) || 'light'
  );
  const [mobilePreviewFrame, setMobilePreviewFrame] = useState<boolean>(
    () => localStorage.getItem(STORAGE_KEYS.previewMode) !== 'desktop'
  );

  const [loggedUsername, setLoggedUsername] = useState<string | null>(() =>
    localStorage.getItem(STORAGE_KEYS.loggedUser)
  );

  // Navegación
  const [activeTab, setActiveTab] = useState<MainTab>('services');
  const [activeAttendanceVisitId, setActiveAttendanceVisitId] = useState<string | null>(null);
  const [activeProfileVisitorId, setActiveProfileVisitorId] = useState<string | null>(null);
  const [showPastoralScreen, setShowPastoralScreen] = useState(false);

  // Suscripción en tiempo real a Firebase Firestore (las mismas colecciones de la app Android)
  useEffect(() => {
    const unsub = subscribeToChurchData({
      onVisits: setVisits,
      onVisitors: setVisitors,
      onAttendance: setAttendance,
      onUsers: (list) => {
        setCloudUsers(list);
        if (list.length > 0) {
          localStorage.setItem(STORAGE_KEYS.localUsers, JSON.stringify(list));
        }
      },
      onSyncStatus: (ok) => setCloudOnline(ok),
    });
    return () => unsub();
  }, []);

  // Aplicar modo claro / oscuro
  useEffect(() => {
    const root = document.documentElement;
    const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
    const isDark = themeMode === 'dark' || (themeMode === 'system' && prefersDark);
    root.classList.toggle('dark', isDark);
  }, [themeMode]);

  const allUsers = useMemo(() => {
    const map = new Map<string, UserAccount>();
    localUsers.forEach((u) => map.set(u.username.toLowerCase(), u));
    cloudUsers.forEach((u) => map.set(u.username.toLowerCase(), u));
    return Array.from(map.values());
  }, [localUsers, cloudUsers]);

  const currentUser = useMemo(() => {
    if (!loggedUsername) return null;
    return (
      allUsers.find((u) => u.username.toLowerCase() === loggedUsername.toLowerCase()) || null
    );
  }, [allUsers, loggedUsername]);

  // Cálculos compartidos
  const absentRows: AbsentRow[] = useMemo(() => {
    const visitDateMap = new Map<string, number>();
    visits.forEach((v) => visitDateMap.set(v.id, v.date));

    const lastByVisitor = new Map<string, number>();
    attendance.forEach((a) => {
      const vDate = visitDateMap.get(a.visitId);
      if (vDate !== undefined) {
        const prev = lastByVisitor.get(a.visitorId) || 0;
        if (vDate > prev) lastByVisitor.set(a.visitorId, vDate);
      }
    });

    return visitors
      .filter((v) => v.esMiembro)
      .map((member) => ({
        visitor: member,
        lastVisitDate: lastByVisitor.get(member.id) ?? null,
      }))
      .sort((a, b) => (a.lastVisitDate || 0) - (b.lastVisitDate || 0));
  }, [visitors, visits, attendance]);

  const absent14Count = useMemo(() => {
    const cutoff = Date.now() - 14 * 24 * 60 * 60 * 1000;
    return absentRows.filter((r) => r.lastVisitDate === null || r.lastVisitDate < cutoff).length;
  }, [absentRows]);

  // Autenticación
  const handleLogin = async (username: string, password: string): Promise<boolean> => {
    const found = allUsers.find((u) => u.username.toLowerCase() === username.trim().toLowerCase());
    if (!found) return false;
    const valid = await verifyPassword(password, found.passwordHash);
    if (!valid) return false;

    if (!isPasswordHashed(found.passwordHash)) {
      const upgraded: UserAccount = {
        ...found,
        passwordHash: await hashPassword(password),
      };
      await saveUserToCloud(upgraded).catch(() => {});
    }
    localStorage.setItem(STORAGE_KEYS.loggedUser, found.username);
    setLoggedUsername(found.username);
    return true;
  };

  const handleRegisterUser = async (
    username: string,
    password: string,
    isAdmin: boolean
  ): Promise<boolean> => {
    const clean = username.trim();
    if (!clean || password.length < 4) return false;
    if (allUsers.some((u) => u.username.toLowerCase() === clean.toLowerCase())) return false;

    const finalAdmin = allUsers.length === 0 ? true : isAdmin;
    const created: UserAccount = {
      username: clean,
      passwordHash: await hashPassword(password),
      isAdmin: finalAdmin,
    };

    const nextLocal = [...allUsers, created];
    setLocalUsers(nextLocal);
    localStorage.setItem(STORAGE_KEYS.localUsers, JSON.stringify(nextLocal));
    await saveUserToCloud(created).catch(() => {});

    if (!currentUser) {
      localStorage.setItem(STORAGE_KEYS.loggedUser, created.username);
      setLoggedUsername(created.username);
    }
    return true;
  };

  const handleExportBackup = () => {
    const payload: BackupData = {
      visits,
      visitors,
      attendance,
      exportedAt: Date.now(),
      churchName,
    };
    const blob = new Blob([JSON.stringify(payload, null, 2)], {
      type: 'application/json;charset=utf-8',
    });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `visits_respaldo_${new Date().toISOString().slice(0, 10)}.json`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleImportBackup = async (backup: BackupData) => {
    await restoreBackupToCloud(backup);
    if (backup.churchName) {
      setChurchName(backup.churchName);
      localStorage.setItem(STORAGE_KEYS.churchName, backup.churchName);
    }
  };

  const activeAttendanceVisit = activeAttendanceVisitId
    ? visits.find((v) => v.id === activeAttendanceVisitId) || null
    : null;

  const activeProfileVisitor = activeProfileVisitorId
    ? visitors.find((v) => v.id === activeProfileVisitorId) || null
    : null;

  const presentIdsForActiveVisit = useMemo(() => {
    if (!activeAttendanceVisitId) return new Set<string>();
    return new Set(
      attendance.filter((a) => a.visitId === activeAttendanceVisitId).map((a) => a.visitorId)
    );
  }, [attendance, activeAttendanceVisitId]);

  const historyForActiveVisitor = useMemo(() => {
    if (!activeProfileVisitorId) return [];
    const attendedVisitIds = new Set(
      attendance.filter((a) => a.visitorId === activeProfileVisitorId).map((a) => a.visitId)
    );
    return visits
      .filter((v) => attendedVisitIds.has(v.id))
      .sort((a, b) => b.date - a.date);
  }, [attendance, visits, activeProfileVisitorId]);

  const toggleFrame = (mobile: boolean) => {
    setMobilePreviewFrame(mobile);
    localStorage.setItem(STORAGE_KEYS.previewMode, mobile ? 'mobile' : 'desktop');
  };

  // Barra superior de desarrollo útil en Google AI Studio / PC para alternar vista celular vs escritorio
  const DevPreviewToolbar = (
    <div className="hidden md:flex items-center justify-between px-5 py-2 bg-slate-900 text-slate-200 text-xs no-print">
      <div className="flex items-center gap-2.5">
        <span className="font-bold text-white">Visits 2.0 Studio</span>
        <span className="text-slate-500">•</span>
        <span className="inline-flex items-center gap-1.5 text-emerald-400">
          {cloudOnline ? <Wifi className="w-3.5 h-3.5" /> : <WifiOff className="w-3.5 h-3.5 text-amber-400" />}
          {cloudOnline ? 'Enlazado en vivo a Firebase (visits-d10e5)' : 'Modo sin conexión'}
        </span>
      </div>
      <div className="flex items-center gap-1 bg-slate-800 p-1 rounded-xl">
        <button
          onClick={() => toggleFrame(true)}
          className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-lg font-medium transition ${
            mobilePreviewFrame ? 'bg-brand-500 text-white' : 'text-slate-300 hover:text-white'
          }`}
        >
          <Smartphone className="w-3.5 h-3.5" /> Vista App Móvil
        </button>
        <button
          onClick={() => toggleFrame(false)}
          className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-lg font-medium transition ${
            !mobilePreviewFrame ? 'bg-brand-500 text-white' : 'text-slate-300 hover:text-white'
          }`}
        >
          <Monitor className="w-3.5 h-3.5" /> Pantalla Completa
        </button>
      </div>
    </div>
  );

  const shellClasses = mobilePreviewFrame
    ? 'md:max-w-[430px] md:mx-auto md:my-5 md:rounded-[36px] md:border-[6px] md:border-slate-900 dark:md:border-slate-800 md:shadow-2xl md:min-h-[820px] overflow-hidden'
    : 'max-w-4xl mx-auto min-h-screen';

  return (
    <div className="min-h-screen bg-slate-100 dark:bg-slate-950">
      {DevPreviewToolbar}

      <div className={`bg-slate-50 dark:bg-slate-950 min-h-screen relative flex flex-col ${shellClasses}`}>
        {!currentUser ? (
          <AuthScreen
            churchName={churchName}
            isRegistered={allUsers.length > 0}
            onLogin={handleLogin}
            onInitialRegister={(u, p) => handleRegisterUser(u, p, true)}
          />
        ) : (
          <>
            {/* Encabezado */}
            <header className="sticky top-0 z-20 bg-white/95 dark:bg-slate-900/95 backdrop-blur-md border-b border-slate-200 dark:border-slate-800 px-4 py-3 flex items-center justify-between">
              <div className="flex items-center gap-3 min-w-0">
                <div className="w-10 h-10 rounded-full bg-white border border-slate-200 shadow-xs p-1 flex items-center justify-center shrink-0">
                  <BrandLogo className="w-full h-full" />
                </div>
                <div className="min-w-0">
                  <h1 className="text-base font-bold text-slate-900 dark:text-white truncate">
                    {churchName}
                  </h1>
                  <p className="text-xs text-slate-500 dark:text-slate-400 truncate">
                    Hola, {currentUser.username} •{' '}
                    {currentUser.isAdmin ? 'Administrador' : 'Equipo'}
                  </p>
                </div>
              </div>

              <button
                onClick={() => {
                  setActiveAttendanceVisitId(null);
                  setActiveProfileVisitorId(null);
                  setShowPastoralScreen(true);
                }}
                title="Cuidado Pastoral"
                className="relative p-2 rounded-xl text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                <Heart
                  className={`w-5 h-5 ${absent14Count > 0 ? 'text-brand-500 fill-brand-500/15' : ''}`}
                />
                {absent14Count > 0 && (
                  <span className="absolute -top-0.5 -right-0.5 min-w-[18px] h-[18px] px-1 rounded-full bg-rose-600 text-white text-[10px] font-bold flex items-center justify-center">
                    {absent14Count}
                  </span>
                )}
              </button>
            </header>

            {/* Contenido */}
            <main className="flex-1 p-4">
              {activeProfileVisitor ? (
                <ProfileView
                  visitor={activeProfileVisitor}
                  history={historyForActiveVisitor}
                  churchName={churchName}
                  countryCode={countryCode}
                  onBack={() => setActiveProfileVisitorId(null)}
                />
              ) : activeAttendanceVisit ? (
                <AttendanceView
                  visit={activeAttendanceVisit}
                  visitors={visitors}
                  presentVisitorIds={presentIdsForActiveVisit}
                  onUpdateVisit={(updated) => {
                    setVisits((prev) =>
                      [updated, ...prev.filter((item) => item.id !== updated.id)].sort(
                        (a, b) => b.date - a.date
                      )
                    );
                    saveVisitToCloud(updated).catch(() => {});
                  }}
                  onToggleAttendance={(visitorId, present) =>
                    setAttendanceInCloud(activeAttendanceVisit.id, visitorId, present)
                  }
                  onBack={() => setActiveAttendanceVisitId(null)}
                />
              ) : showPastoralScreen ? (
                <PastoralView
                  absentRows={absentRows}
                  churchName={churchName}
                  countryCode={countryCode}
                  onSelectMember={(v) => setActiveProfileVisitorId(v.id)}
                  onBack={() => setShowPastoralScreen(false)}
                />
              ) : activeTab === 'services' ? (
                <ServicesView
                  visits={visits}
                  isAdmin={currentUser.isAdmin}
                  absentCount={absent14Count}
                  onSaveVisit={(v) => {
                    setVisits((prev) =>
                      [v, ...prev.filter((item) => item.id !== v.id)].sort((a, b) => b.date - a.date)
                    );
                    saveVisitToCloud(v).catch(() => {});
                  }}
                  onDeleteVisit={(v) => {
                    setVisits((prev) => prev.filter((item) => item.id !== v.id));
                    deleteVisitFromCloud(v.id, attendance).catch(() => {});
                  }}
                  onOpenAttendance={(v) => setActiveAttendanceVisitId(v.id)}
                  onOpenPastoral={() => setShowPastoralScreen(true)}
                />
              ) : activeTab === 'new_visitors' ? (
                <DirectoryView
                  visitors={visitors.filter((v) => v.esNuevo && !v.esMiembro)}
                  isMembersTab={false}
                  isAdmin={currentUser.isAdmin}
                  churchName={churchName}
                  countryCode={countryCode}
                  onSaveVisitor={(v) => saveVisitorToCloud(v)}
                  onDeleteVisitor={(v) => deleteVisitorFromCloud(v.id, attendance)}
                  onSelectProfile={(v) => setActiveProfileVisitorId(v.id)}
                />
              ) : activeTab === 'members' ? (
                <DirectoryView
                  visitors={visitors.filter((v) => v.esMiembro)}
                  isMembersTab={true}
                  isAdmin={currentUser.isAdmin}
                  churchName={churchName}
                  countryCode={countryCode}
                  onSaveVisitor={(v) => saveVisitorToCloud(v)}
                  onDeleteVisitor={(v) => deleteVisitorFromCloud(v.id, attendance)}
                  onSelectProfile={(v) => setActiveProfileVisitorId(v.id)}
                />
              ) : activeTab === 'stats' ? (
                <StatsView visits={visits} churchName={churchName} />
              ) : (
                <SettingsView
                  currentUser={currentUser}
                  users={allUsers}
                  churchName={churchName}
                  countryCode={countryCode}
                  themeMode={themeMode}
                  absentCount={absent14Count}
                  visits={visits}
                  visitors={visitors}
                  onUpdateIdentity={(newName, newCode) => {
                    const cleanName = newName.trim() || 'Ministerio de Recepción';
                    const cleanCode = newCode.trim().startsWith('+')
                      ? newCode.trim()
                      : `+${newCode.replace(/\D/g, '') || '57'}`;
                    setChurchName(cleanName);
                    setCountryCode(cleanCode);
                    localStorage.setItem(STORAGE_KEYS.churchName, cleanName);
                    localStorage.setItem(STORAGE_KEYS.countryCode, cleanCode);
                  }}
                  onUpdateTheme={(mode) => {
                    setThemeMode(mode);
                    localStorage.setItem(STORAGE_KEYS.themeMode, mode);
                  }}
                  onOpenPastoral={() => setShowPastoralScreen(true)}
                  onCreateUser={handleRegisterUser}
                  onDeleteUser={(username) => deleteUserFromCloud(username)}
                  onExportBackup={handleExportBackup}
                  onImportBackup={handleImportBackup}
                  onLogout={() => {
                    localStorage.removeItem(STORAGE_KEYS.loggedUser);
                    setLoggedUsername(null);
                  }}
                />
              )}
            </main>

            {/* Barra de navegación inferior */}
            {!activeAttendanceVisit && !activeProfileVisitor && !showPastoralScreen && (
              <nav className="sticky bottom-0 z-20 bg-white dark:bg-slate-900 border-t border-slate-200 dark:border-slate-800 px-2 py-1.5 grid grid-cols-5 no-print">
                {(
                  [
                    { id: 'services', label: 'Servicios', icon: Church },
                    { id: 'new_visitors', label: 'Nuevos', icon: UserPlus },
                    { id: 'members', label: 'Miembros', icon: Users },
                    { id: 'stats', label: 'Análisis', icon: BarChart3 },
                    { id: 'settings', label: 'Ajustes', icon: Settings },
                  ] as const
                ).map((tab) => {
                  const Icon = tab.icon;
                  const selected = activeTab === tab.id;
                  return (
                    <button
                      key={tab.id}
                      onClick={() => setActiveTab(tab.id)}
                      className="flex flex-col items-center justify-center py-1 gap-0.5 rounded-xl transition"
                    >
                      <div
                        className={`px-3.5 py-1 rounded-full transition ${
                          selected
                            ? 'bg-brand-100 dark:bg-blue-950 text-brand-500 dark:text-blue-400'
                            : 'text-slate-500 dark:text-slate-400'
                        }`}
                      >
                        <Icon className="w-4 h-4" />
                      </div>
                      <span
                        className={`text-[11px] font-medium ${
                          selected
                            ? 'text-brand-500 dark:text-blue-400 font-semibold'
                            : 'text-slate-500 dark:text-slate-400'
                        }`}
                      >
                        {tab.label}
                      </span>
                    </button>
                  );
                })}
              </nav>
            )}
          </>
        )}
      </div>
    </div>
  );
}

const AuthScreen: React.FC<{
  churchName: string;
  isRegistered: boolean;
  onLogin: (u: string, p: string) => Promise<boolean>;
  onInitialRegister: (u: string, p: string) => Promise<boolean>;
}> = ({ churchName, isRegistered, onLogin, onInitialRegister }) => {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPass, setConfirmPass] = useState('');
  const [showPass, setShowPass] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const isSetup = !isRegistered;

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!username.trim() || !password) {
      setError('Completa el usuario y la contraseña.');
      return;
    }
    if (isSetup && password.length < 4) {
      setError('Usa una contraseña de al menos 4 caracteres.');
      return;
    }
    if (isSetup && password !== confirmPass) {
      setError('Las contraseñas no coinciden.');
      return;
    }

    setError('');
    setBusy(true);
    const ok = isSetup
      ? await onInitialRegister(username.trim(), password)
      : await onLogin(username.trim(), password);
    setBusy(false);

    if (!ok) {
      setError(
        isSetup
          ? 'No se pudo crear la cuenta inicial.'
          : 'Usuario o contraseña incorrectos.'
      );
    }
  };

  return (
    <div className="flex-1 flex flex-col items-center justify-center p-6 bg-gradient-to-b from-brand-100/60 via-slate-50 to-slate-50 dark:from-blue-950/30 dark:via-slate-950 dark:to-slate-950">
      <div className="w-24 h-24 rounded-full bg-white shadow-md border border-slate-200 p-3 flex items-center justify-center">
        <BrandLogo className="w-full h-full" />
      </div>

      <h1 className="mt-4 text-xl font-extrabold text-center">{churchName}</h1>
      <span className="mt-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-slate-200/80 dark:bg-slate-800 text-slate-700 dark:text-slate-300">
        {isSetup ? 'Configuración inicial de Administrador' : 'Gestión de Asistencia y Cuidado Pastoral'}
      </span>

      <form
        onSubmit={submit}
        className="mt-6 w-full max-w-sm bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-3xl p-6 shadow-sm space-y-4"
      >
        <div>
          <h2 className="text-lg font-bold">
            {isSetup ? 'Crear cuenta de Administrador' : 'Iniciar sesión'}
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
            {isSetup
              ? 'Esta primera cuenta tendrá acceso total y quedará sincronizada con tu app móvil.'
              : 'Ingresa con las mismas credenciales de tu equipo.'}
          </p>
        </div>

        <div className="relative">
          <User className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={username}
            onChange={(e) => {
              setUsername(e.target.value);
              setError('');
            }}
            placeholder="Usuario"
            className="w-full pl-10 pr-3.5 py-2.5 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
          />
        </div>

        <div className="relative">
          <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type={showPass ? 'text' : 'password'}
            value={password}
            onChange={(e) => {
              setPassword(e.target.value);
              setError('');
            }}
            placeholder="Contraseña"
            className="w-full pl-10 pr-10 py-2.5 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
          />
          <button
            type="button"
            onClick={() => setShowPass(!showPass)}
            className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400"
          >
            {showPass ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
          </button>
        </div>

        {isSetup && (
          <div className="relative">
            <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type={showPass ? 'text' : 'password'}
              value={confirmPass}
              onChange={(e) => {
                setConfirmPass(e.target.value);
                setError('');
              }}
              placeholder="Confirmar contraseña"
              className="w-full pl-10 pr-3.5 py-2.5 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
            />
          </div>
        )}

        {error && (
          <div className="p-2.5 rounded-xl bg-rose-50 dark:bg-rose-950/50 text-rose-600 dark:text-rose-300 text-xs font-medium">
            {error}
          </div>
        )}

        <button
          type="submit"
          disabled={busy}
          className="w-full py-3 rounded-xl bg-brand-500 hover:bg-brand-600 text-white text-sm font-semibold shadow-sm transition disabled:opacity-50"
        >
          {busy ? 'Verificando...' : isSetup ? 'Crear Administrador y Entrar' : 'Ingresar'}
        </button>
      </form>
    </div>
  );
};
