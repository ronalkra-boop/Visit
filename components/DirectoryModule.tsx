import React, { useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  Cake,
  Calendar,
  Camera,
  ChevronDown,
  ChevronUp,
  Church,
  Edit2,
  FileText,
  Info,
  Mail,
  MapPin,
  MessageCircle,
  Phone,
  Plus,
  RefreshCw,
  Star,
  Trash2,
  UserPlus,
  Users,
} from 'lucide-react';
import { Visit, Visitor } from '../types';
import {
  compressAvatarFile,
  dateInputToLocalNoonMillis,
  formatBirthday,
  formatFriendlyDate,
  formatShortDate,
  generateId,
  isBirthdaySoon,
  millisToDateInput,
  openWhatsAppChat,
} from '../utils/helpers';
import { Avatar, EmptyState, KpiCard, PhotoZoomModal, SearchBar } from './SharedUI';

export const DirectoryView: React.FC<{
  visitors: Visitor[];
  isMembersTab: boolean;
  isAdmin: boolean;
  churchName: string;
  countryCode: string;
  onSaveVisitor: (visitor: Visitor) => void;
  onDeleteVisitor: (visitor: Visitor) => void;
  onSelectProfile: (visitor: Visitor) => void;
}> = ({
  visitors,
  isMembersTab,
  isAdmin,
  churchName,
  countryCode,
  onSaveVisitor,
  onDeleteVisitor,
  onSelectProfile,
}) => {
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState('Todos');
  const [expandedId, setExpandedId] = useState<string | null>(null);
  const [showForm, setShowForm] = useState(false);
  const [editing, setEditing] = useState<Visitor | null>(null);
  const [deleting, setDeleting] = useState<Visitor | null>(null);
  const [moving, setMoving] = useState<Visitor | null>(null);
  const [zoomPhoto, setZoomPhoto] = useState<{ url: string; name: string } | null>(null);

  const filterChips = isMembersTab
    ? ['Todos', 'Cumpleaños próximos', 'Adultos', 'Niños']
    : ['Todos', 'Este mes', 'Cristianos', 'Niños'];

  const filtered = useMemo(() => {
    const now = new Date();
    return visitors.filter((p) => {
      const fOk =
        filter === 'Cumpleaños próximos'
          ? isBirthdaySoon(p.birthday, 30)
          : filter === 'Este mes'
          ? (() => {
              const d = new Date(p.firstVisitDate);
              return d.getMonth() === now.getMonth() && d.getFullYear() === now.getFullYear();
            })()
          : filter === 'Cristianos'
          ? p.isChristian
          : filter === 'Adultos'
          ? !p.isChild
          : filter === 'Niños'
          ? Boolean(p.isChild)
          : true;

      const q = query.trim().toLowerCase();
      const qOk =
        !q ||
        p.name.toLowerCase().includes(q) ||
        p.phoneNumber.includes(q) ||
        p.address.toLowerCase().includes(q);
      return fOk && qOk;
    });
  }, [visitors, filter, query]);

  return (
    <div className="space-y-4 pb-24">
      <SearchBar
        value={query}
        onChange={setQuery}
        placeholder="Buscar por nombre, teléfono o dirección..."
      />

      <div className="flex gap-2 overflow-x-auto pb-1">
        {filterChips.map((chip) => (
          <button
            key={chip}
            onClick={() => setFilter(chip)}
            className={`px-3.5 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap border transition ${
              filter === chip
                ? 'bg-brand-500 text-white border-brand-500'
                : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300'
            }`}
          >
            {chip}
          </button>
        ))}
      </div>

      {filtered.length === 0 ? (
        <EmptyState
          icon={isMembersTab ? <Users className="w-8 h-8" /> : <UserPlus className="w-8 h-8" />}
          title={
            visitors.length === 0
              ? isMembersTab
                ? 'Sin miembros registrados'
                : 'Sin personas nuevas registradas'
              : 'No se encontraron coincidencias'
          }
          subtitle={
            visitors.length === 0
              ? isMembersTab
                ? 'Agrega a los miembros de la iglesia para gestionar su directorio, cumpleaños y cuidado pastoral.'
                : 'Registra a quienes visitan la iglesia por primera vez para brindarles seguimiento.'
              : 'Prueba cambiando el filtro activo o limpiando la búsqueda.'
          }
        />
      ) : (
        <div className="space-y-3">
          {filtered.map((person) => {
            const isExpanded = expandedId === person.id;
            const bdaySoon = isBirthdaySoon(person.birthday, 14);
            const subtitle = person.phoneNumber
              ? person.phoneNumber
              : isMembersTab && person.birthday
              ? `Cumpleaños: ${formatBirthday(person.birthday)}`
              : !isMembersTab
              ? `Primera visita: ${formatShortDate(person.firstVisitDate)}`
              : 'Sin teléfono registrado';

            return (
              <div
                key={person.id}
                className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl overflow-hidden shadow-sm"
              >
                <div
                  onClick={() => setExpandedId(isExpanded ? null : person.id)}
                  className="p-3.5 flex items-center justify-between gap-3 cursor-pointer hover:bg-slate-50/70 dark:hover:bg-slate-800/40"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <Avatar
                      name={person.name}
                      photoUrl={person.photoUrl}
                      onClick={() => {
                        if (person.photoUrl) setZoomPhoto({ url: person.photoUrl, name: person.name });
                      }}
                    />
                    <div className="min-w-0">
                      <h4 className="text-sm font-semibold text-slate-900 dark:text-white truncate">
                        {person.name}
                      </h4>
                      <p className="text-xs text-slate-500 dark:text-slate-400 truncate">
                        {subtitle}
                      </p>
                    </div>
                  </div>

                  <div className="flex items-center gap-2 shrink-0">
                    {bdaySoon && (
                      <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-amber-100 text-amber-800 dark:bg-amber-900/40 dark:text-amber-300">
                        <Cake className="w-3 h-3" /> Cumpleaños
                      </span>
                    )}
                    {!bdaySoon && person.isChild && (
                      <span className="px-2 py-0.5 rounded-full text-[11px] font-semibold bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300">
                        Niño/a
                      </span>
                    )}
                    {isExpanded ? (
                      <ChevronUp className="w-4 h-4 text-slate-400" />
                    ) : (
                      <ChevronDown className="w-4 h-4 text-slate-400" />
                    )}
                  </div>
                </div>

                {isExpanded && (
                  <div className="px-3.5 pb-3.5 pt-3 border-t border-slate-100 dark:border-slate-800 space-y-3">
                    <div className="text-xs text-slate-600 dark:text-slate-300 space-y-1">
                      {!isMembersTab && (
                        <div>Primera visita: {formatFriendlyDate(person.firstVisitDate)}</div>
                      )}
                      {person.birthday && (
                        <div>Cumpleaños: {formatBirthday(person.birthday)}</div>
                      )}
                      {person.address && <div>Dirección: {person.address}</div>}
                      {person.previousChurch && (
                        <div>Iglesia anterior: {person.previousChurch}</div>
                      )}
                      {person.notes && <div>Notas: {person.notes}</div>}
                    </div>

                    <div className="flex items-center justify-between pt-1">
                      <div className="flex items-center gap-2">
                        <button
                          onClick={() => onSelectProfile(person)}
                          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-brand-100 dark:bg-blue-950 text-brand-700 dark:text-blue-300 text-xs font-semibold"
                        >
                          <Info className="w-3.5 h-3.5" /> Ver Perfil
                        </button>
                        {person.phoneNumber && (
                          <>
                            <button
                              onClick={() => {
                                const msg = isMembersTab
                                  ? `Hola ${person.name} 👋, te saludamos de ${churchName}. ¡Esperamos verte en nuestro próximo servicio! Bendiciones. 🙏`
                                  : `Hola ${person.name} 👋, gracias por visitarnos en ${churchName}. Fue una alegría contar contigo. ¡Esperamos verte pronto nuevamente! Bendiciones. ✨🙏`;
                                openWhatsAppChat(person.phoneNumber, msg, countryCode);
                              }}
                              title="Enviar WhatsApp"
                              className="w-8 h-8 rounded-full bg-emerald-600 text-white flex items-center justify-center hover:bg-emerald-700"
                            >
                              <MessageCircle className="w-4 h-4" />
                            </button>
                            <a
                              href={`tel:${person.phoneNumber.replace(/[^\d+]/g, '')}`}
                              title="Llamar"
                              className="w-8 h-8 rounded-full bg-blue-100 dark:bg-slate-800 text-brand-500 flex items-center justify-center"
                            >
                              <Phone className="w-4 h-4" />
                            </a>
                          </>
                        )}
                      </div>

                      <div className="flex items-center gap-1">
                        <button
                          onClick={() => setMoving(person)}
                          title={isMembersTab ? 'Mover a Nuevas Visitas' : 'Integrar como Miembro'}
                          className="p-2 rounded-xl text-amber-600 hover:bg-amber-50 dark:hover:bg-slate-800"
                        >
                          {isMembersTab ? (
                            <RefreshCw className="w-4 h-4 text-slate-500" />
                          ) : (
                            <Star className="w-4 h-4" />
                          )}
                        </button>
                        <button
                          onClick={() => {
                            setEditing(person);
                            setShowForm(true);
                          }}
                          title="Editar"
                          className="p-2 rounded-xl text-brand-500 hover:bg-blue-50 dark:hover:bg-slate-800"
                        >
                          <Edit2 className="w-4 h-4" />
                        </button>
                        {isAdmin && (
                          <button
                            onClick={() => setDeleting(person)}
                            title="Eliminar"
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

      <button
        onClick={() => {
          setEditing(null);
          setShowForm(true);
        }}
        className="fixed bottom-20 right-5 z-30 inline-flex items-center gap-2 px-4 py-3 rounded-2xl bg-brand-500 hover:bg-brand-600 text-white text-sm font-semibold shadow-lg shadow-brand-500/25 transition"
      >
        <Plus className="w-5 h-5" /> {isMembersTab ? 'Nuevo Miembro' : 'Nueva Visita'}
      </button>

      {showForm && (
        <VisitorFormModal
          initial={editing}
          isMembersTab={isMembersTab}
          onClose={() => {
            setShowForm(false);
            setEditing(null);
          }}
          onSave={(saved) => {
            onSaveVisitor(saved);
            setShowForm(false);
            setEditing(null);
          }}
        />
      )}

      {moving && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white dark:bg-slate-900 rounded-2xl max-w-sm w-full p-5 border border-slate-200 dark:border-slate-800 space-y-4">
            <h3 className="text-base font-bold">
              {moving.esMiembro ? 'Mover a Nuevas Visitas' : 'Integrar como Miembro'}
            </h3>
            <p className="text-sm text-slate-600 dark:text-slate-300">
              ¿Confirmas mover a <strong>{moving.name}</strong> al directorio de{' '}
              {moving.esMiembro ? 'Personas Nuevas' : 'Miembros'}?
            </p>
            <div className="flex justify-end gap-2">
              <button
                onClick={() => setMoving(null)}
                className="px-4 py-2 rounded-xl text-sm text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800"
              >
                Cancelar
              </button>
              <button
                onClick={() => {
                  const toMembers = !moving.esMiembro;
                  onSaveVisitor({
                    ...moving,
                    esMiembro: toMembers,
                    esNuevo: !toMembers,
                  });
                  setMoving(null);
                }}
                className="px-4 py-2 rounded-xl text-sm font-semibold bg-brand-500 text-white"
              >
                Confirmar
              </button>
            </div>
          </div>
        </div>
      )}

      {deleting && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
          <div className="bg-white dark:bg-slate-900 rounded-2xl max-w-sm w-full p-5 border border-slate-200 dark:border-slate-800 space-y-4">
            <h3 className="text-base font-bold">Eliminar registro</h3>
            <p className="text-sm text-slate-600 dark:text-slate-300">
              ¿Deseas eliminar permanentemente a <strong>{deleting.name}</strong>?
            </p>
            <div className="flex justify-end gap-2">
              <button
                onClick={() => setDeleting(null)}
                className="px-4 py-2 rounded-xl text-sm text-slate-600 dark:text-slate-300"
              >
                Cancelar
              </button>
              <button
                onClick={() => {
                  onDeleteVisitor(deleting);
                  setDeleting(null);
                }}
                className="px-4 py-2 rounded-xl text-sm font-semibold bg-rose-600 text-white"
              >
                Eliminar
              </button>
            </div>
          </div>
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

const VisitorFormModal: React.FC<{
  initial: Visitor | null;
  isMembersTab: boolean;
  onClose: () => void;
  onSave: (v: Visitor) => void;
}> = ({ initial, isMembersTab, onClose, onSave }) => {
  const fileRef = useRef<HTMLInputElement | null>(null);
  const [name, setName] = useState(initial?.name || '');
  const [phone, setPhone] = useState(initial?.phoneNumber || '');
  const [email, setEmail] = useState(initial?.email || '');
  const [address, setAddress] = useState(initial?.address || '');
  const [isChild, setIsChild] = useState(Boolean(initial?.isChild));
  const [birthdayStr, setBirthdayStr] = useState(
    initial?.birthday ? millisToDateInput(initial.birthday) : ''
  );
  const [firstVisitStr, setFirstVisitStr] = useState(
    millisToDateInput(initial?.firstVisitDate || Date.now())
  );
  const [isChristian, setIsChristian] = useState(
    initial ? initial.isChristian : isMembersTab
  );
  const [previousChurch, setPreviousChurch] = useState(initial?.previousChurch || '');
  const [notes, setNotes] = useState(initial?.notes || '');
  const [photoUrl, setPhotoUrl] = useState<string | null>(initial?.photoUrl || null);

  const esMiembro = initial ? initial.esMiembro : isMembersTab;
  const esNuevo = initial ? initial.esNuevo : !isMembersTab;

  const handlePhotoChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await compressAvatarFile(file, 320);
      setPhotoUrl(dataUrl);
    } catch {
      // ignore invalid image
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white dark:bg-slate-900 rounded-2xl max-w-md w-full p-5 border border-slate-200 dark:border-slate-800 shadow-2xl max-h-[90vh] overflow-y-auto space-y-4">
        <h3 className="text-lg font-bold">
          {initial ? 'Editar Perfil' : isMembersTab ? 'Registrar Miembro' : 'Registrar Nueva Visita'}
        </h3>

        <div className="flex flex-col items-center gap-2">
          <Avatar name={name || '+'} photoUrl={photoUrl} sizeClass="w-20 h-20 text-xl" />
          <input
            ref={fileRef}
            type="file"
            accept="image/*"
            onChange={handlePhotoChange}
            className="hidden"
          />
          <div className="flex gap-2">
            <button
              type="button"
              onClick={() => fileRef.current?.click()}
              className="inline-flex items-center gap-1.5 text-xs font-semibold text-brand-500 hover:underline"
            >
              <Camera className="w-3.5 h-3.5" />
              {photoUrl ? 'Cambiar foto' : 'Subir foto'}
            </button>
            {photoUrl && (
              <button
                type="button"
                onClick={() => setPhotoUrl(null)}
                className="text-xs font-semibold text-rose-600 hover:underline"
              >
                Quitar
              </button>
            )}
          </div>
        </div>

        <div className="space-y-3">
          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
              Nombre completo *
            </label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Ej. María Fernanda Gómez"
              className="w-full px-3.5 py-2.5 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
            />
          </div>

          <div className="grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => setIsChild(false)}
              className={`py-2 rounded-xl text-xs font-semibold border ${
                !isChild
                  ? 'bg-brand-500 text-white border-brand-500'
                  : 'bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700'
              }`}
            >
              Adulto / Joven
            </button>
            <button
              type="button"
              onClick={() => setIsChild(true)}
              className={`py-2 rounded-xl text-xs font-semibold border ${
                isChild
                  ? 'bg-brand-500 text-white border-brand-500'
                  : 'bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700'
              }`}
            >
              Niño / Niña
            </button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
                Teléfono / WhatsApp
              </label>
              <input
                type="tel"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="300 123 4567"
                className="w-full px-3.5 py-2 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
                Correo (opcional)
              </label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="correo@ejemplo.com"
                className="w-full px-3.5 py-2 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
                Cumpleaños (opcional)
              </label>
              <input
                type="date"
                value={birthdayStr}
                onChange={(e) => setBirthdayStr(e.target.value)}
                className="w-full px-3.5 py-2 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
              />
            </div>
            {!esMiembro && (
              <div>
                <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
                  Primera visita
                </label>
                <input
                  type="date"
                  value={firstVisitStr}
                  onChange={(e) => setFirstVisitStr(e.target.value)}
                  className="w-full px-3.5 py-2 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
                />
              </div>
            )}
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
              Dirección / Barrio
            </label>
            <input
              type="text"
              value={address}
              onChange={(e) => setAddress(e.target.value)}
              placeholder="Dirección o sector..."
              className="w-full px-3.5 py-2 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
            />
          </div>

          <label className="flex items-center gap-2 text-sm cursor-pointer">
            <input
              type="checkbox"
              checked={isChristian}
              onChange={(e) => setIsChristian(e.target.checked)}
              className="rounded border-slate-300 text-brand-500 focus:ring-brand-500"
            />
            <span>¿Asistía antes a una iglesia cristiana?</span>
          </label>

          {isChristian && (
            <div>
              <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
                Iglesia de procedencia
              </label>
              <input
                type="text"
                value={previousChurch}
                onChange={(e) => setPreviousChurch(e.target.value)}
                placeholder="Nombre de la iglesia anterior"
                className="w-full px-3.5 py-2 rounded-xl text-sm bg-slate-50 dark:bg-slate-800 border border-slate-200 dark:border-slate-700"
              />
            </div>
          )}

          <div>
            <label className="block text-xs font-semibold text-slate-600 dark:text-slate-400 mb-1">
              Notas / Petición de oración
            </label>
            <textarea
              rows={2}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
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
            disabled={!name.trim()}
            onClick={() => {
              if (!name.trim()) return;
              onSave({
                id: initial?.id || generateId(),
                name: name.trim(),
                phoneNumber: phone.trim(),
                email: email.trim(),
                address: address.trim(),
                esNuevo,
                esMiembro,
                isChristian,
                previousChurch: isChristian ? previousChurch.trim() : '',
                photoUrl,
                firstVisitDate: dateInputToLocalNoonMillis(firstVisitStr),
                birthday: birthdayStr ? dateInputToLocalNoonMillis(birthdayStr) : null,
                notes: notes.trim(),
                isChild,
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

export const ProfileView: React.FC<{
  visitor: Visitor;
  history: Visit[];
  churchName: string;
  countryCode: string;
  onBack: () => void;
}> = ({ visitor, history, churchName, countryCode, onBack }) => {
  const [zoom, setZoom] = useState(false);

  return (
    <div className="space-y-4 pb-10">
      <div className="flex items-center gap-3">
        <button
          onClick={onBack}
          className="p-2 rounded-xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800"
        >
          <ArrowLeft className="w-4 h-4" />
        </button>
        <div>
          <h2 className="text-base font-bold">
            {visitor.esMiembro ? 'Perfil del Miembro' : 'Perfil de Visita'}
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400">{visitor.name}</p>
        </div>
      </div>

      {/* Hero */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-5 flex flex-col items-center text-center">
        <Avatar
          name={visitor.name}
          photoUrl={visitor.photoUrl}
          sizeClass="w-22 h-22 text-2xl"
          onClick={() => setZoom(true)}
        />
        <h3 className="mt-3 text-lg font-bold">{visitor.name}</h3>
        <div className="mt-2 flex flex-wrap justify-center gap-2">
          <span
            className={`px-3 py-0.5 rounded-full text-xs font-semibold ${
              visitor.esMiembro
                ? 'bg-brand-100 text-brand-700 dark:bg-blue-950 dark:text-blue-300'
                : 'bg-emerald-100 text-emerald-700 dark:bg-emerald-950 dark:text-emerald-300'
            }`}
          >
            {visitor.esMiembro ? 'Miembro activo' : 'Nueva visita'}
          </span>
          <span className="px-3 py-0.5 rounded-full text-xs font-semibold bg-slate-100 dark:bg-slate-800">
            {visitor.isChild ? 'Niño/a' : 'Adulto'}
          </span>
          {visitor.isChristian && (
            <span className="px-3 py-0.5 rounded-full text-xs font-semibold bg-slate-100 dark:bg-slate-800">
              Cristiano
            </span>
          )}
        </div>

        {(visitor.phoneNumber || visitor.email) && (
          <div className="mt-4 flex flex-wrap justify-center gap-2 w-full">
            {visitor.phoneNumber && (
              <>
                <a
                  href={`tel:${visitor.phoneNumber.replace(/[^\d+]/g, '')}`}
                  className="flex-1 min-w-[110px] inline-flex items-center justify-center gap-2 py-2.5 px-3 rounded-xl bg-brand-500 text-white text-xs font-semibold"
                >
                  <Phone className="w-4 h-4" /> Llamar
                </a>
                <button
                  onClick={() =>
                    openWhatsAppChat(
                      visitor.phoneNumber,
                      `Hola ${visitor.name} 👋, te saludamos de ${churchName}. ¡Esperamos que tengas una excelente semana! Bendiciones. 🙏✨`,
                      countryCode
                    )
                  }
                  className="flex-1 min-w-[110px] inline-flex items-center justify-center gap-2 py-2.5 px-3 rounded-xl bg-emerald-600 text-white text-xs font-semibold"
                >
                  <MessageCircle className="w-4 h-4" /> WhatsApp
                </button>
              </>
            )}
            {visitor.email && (
              <a
                href={`mailto:${visitor.email}`}
                className="inline-flex items-center justify-center gap-2 py-2.5 px-3 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs font-semibold"
              >
                <Mail className="w-4 h-4" /> Correo
              </a>
            )}
          </div>
        )}
      </div>

      {/* KPIs */}
      <div className="grid grid-cols-2 gap-3">
        <KpiCard
          label="Asistencias"
          value={history.length}
          subtitle="Servicios registrados"
          icon={<Church className="w-4 h-4" />}
        />
        <KpiCard
          label="Última asistencia"
          value={history[0] ? formatShortDate(history[0].date) : 'Sin registro'}
          subtitle={history[0]?.serviceName || 'Aún sin pase nominal'}
          icon={<Calendar className="w-4 h-4" />}
          accent="emerald"
        />
      </div>

      {/* Detalles */}
      <div className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-2xl p-4 space-y-3 text-sm">
        <h4 className="font-bold text-sm">Información Personal y Seguimiento</h4>
        <div className="space-y-2.5 text-xs">
          <DetailRow
            icon={<Calendar className="w-4 h-4 text-brand-500" />}
            label="Primera visita"
            value={formatFriendlyDate(visitor.firstVisitDate)}
          />
          {visitor.birthday && (
            <DetailRow
              icon={<Cake className="w-4 h-4 text-brand-500" />}
              label="Cumpleaños"
              value={formatBirthday(visitor.birthday)}
            />
          )}
          {visitor.phoneNumber && (
            <DetailRow
              icon={<Phone className="w-4 h-4 text-brand-500" />}
              label="Teléfono"
              value={visitor.phoneNumber}
            />
          )}
          {visitor.email && (
            <DetailRow
              icon={<Mail className="w-4 h-4 text-brand-500" />}
              label="Correo electrónico"
              value={visitor.email}
            />
          )}
          {visitor.address && (
            <div className="flex items-center justify-between gap-2">
              <DetailRow
                icon={<MapPin className="w-4 h-4 text-brand-500" />}
                label="Dirección"
                value={visitor.address}
              />
              <a
                href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(
                  visitor.address
                )}`}
                target="_blank"
                rel="noreferrer"
                className="px-2.5 py-1 rounded-lg bg-slate-100 dark:bg-slate-800 text-xs font-semibold text-brand-500"
              >
                Mapa
              </a>
            </div>
          )}
          {visitor.previousChurch && (
            <DetailRow
              icon={<Church className="w-4 h-4 text-brand-500" />}
              label="Iglesia anterior"
              value={visitor.previousChurch}
            />
          )}
          {visitor.notes && (
            <DetailRow
              icon={<FileText className="w-4 h-4 text-brand-500" />}
              label="Notas"
              value={visitor.notes}
            />
          )}
        </div>
      </div>

      {/* Historial */}
      <div className="space-y-2">
        <h4 className="font-bold text-sm">Historial de Servicios ({history.length})</h4>
        {history.length === 0 ? (
          <EmptyState
            icon={<Calendar className="w-7 h-7" />}
            title="Sin asistencias nominales aún"
            subtitle={`Cuando marques a ${visitor.name} en el Pase de Lista Individual aparecerá aquí.`}
          />
        ) : (
          history.map((v) => (
            <div
              key={v.id}
              className="bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 rounded-xl p-3.5 flex items-center gap-3"
            >
              <Calendar className="w-4 h-4 text-brand-500 shrink-0" />
              <div>
                <div className="text-sm font-semibold">{v.serviceName}</div>
                <div className="text-xs text-slate-500 dark:text-slate-400">
                  {formatFriendlyDate(v.date)}
                </div>
              </div>
            </div>
          ))
        )}
      </div>

      {zoom && (
        <PhotoZoomModal
          photoUrl={visitor.photoUrl}
          title={visitor.name}
          onClose={() => setZoom(false)}
        />
      )}
    </div>
  );
};

const DetailRow: React.FC<{ icon: React.ReactNode; label: string; value: string }> = ({
  icon,
  label,
  value,
}) => (
  <div className="flex items-start gap-2.5">
    <div className="mt-0.5">{icon}</div>
    <div>
      <div className="text-[11px] text-slate-500 dark:text-slate-400">{label}</div>
      <div className="text-sm text-slate-900 dark:text-slate-100">{value}</div>
    </div>
  </div>
);
