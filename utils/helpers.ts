import { totalAttendanceOf, totalMembersOf, totalNewVisitorsOf, Visit, Visitor } from '../types';

export function generateId(): string {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return crypto.randomUUID();
  }
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === 'x' ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

// Convierte "YYYY-MM-DD" de un <input type="date"> a las 12:00 del mediodía local (evita desfase -1 día UTC)
export function dateInputToLocalNoonMillis(dateStr: string): number {
  const [y, m, d] = dateStr.split('-').map(Number);
  if (!y || !m || !d) return Date.now();
  return new Date(y, m - 1, d, 12, 0, 0, 0).getTime();
}

export function millisToDateInput(millis: number): string {
  const dt = new Date(millis);
  const y = dt.getFullYear();
  const m = String(dt.getMonth() + 1).padStart(2, '0');
  const d = String(dt.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function formatShortDate(millis: number): string {
  return new Intl.DateTimeFormat('es-CO', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(millis));
}

export function formatCompactDate(millis: number): string {
  return new Intl.DateTimeFormat('es-CO', {
    day: '2-digit',
    month: '2-digit',
  }).format(new Date(millis));
}

export function formatFriendlyDate(millis: number): string {
  const str = new Intl.DateTimeFormat('es-CO', {
    weekday: 'short',
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  }).format(new Date(millis));
  return str.charAt(0).toUpperCase() + str.slice(1);
}

export function formatDayNumber(millis: number): string {
  return String(new Date(millis).getDate()).padStart(2, '0');
}

export function formatMonthAbbrev(millis: number): string {
  return new Intl.DateTimeFormat('es-CO', { month: 'short' })
    .format(new Date(millis))
    .replace('.', '')
    .toUpperCase();
}

export function formatBirthday(millis: number): string {
  return new Intl.DateTimeFormat('es-CO', {
    day: '2-digit',
    month: 'long',
  }).format(new Date(millis));
}

export function daysSince(millis: number): number {
  const diff = Math.max(0, Date.now() - millis);
  return Math.floor(diff / (1000 * 60 * 60 * 24));
}

export function isBirthdaySoon(birthdayMillis: number | null, withinDays = 14): boolean {
  if (!birthdayMillis) return false;
  const now = new Date();
  const bday = new Date(birthdayMillis);
  const next = new Date(now.getFullYear(), bday.getMonth(), bday.getDate(), 23, 59, 59);
  if (next.getTime() < now.getTime()) {
    next.setFullYear(now.getFullYear() + 1);
  }
  const diffDays = Math.floor((next.getTime() - now.getTime()) / (1000 * 60 * 60 * 24));
  return diffDays >= 0 && diffDays <= withinDays;
}

export function openWhatsAppChat(rawPhone: string, message: string, countryCode = '+57'): void {
  const cleaned = rawPhone.replace(/[^\d+]/g, '');
  if (!cleaned) return;
  const prefix = countryCode.startsWith('+') ? countryCode : `+${countryCode.replace(/\D/g, '')}`;
  const full = cleaned.startsWith('+') ? cleaned.slice(1) : `${prefix.slice(1)}${cleaned}`;
  const url = `https://api.whatsapp.com/send?phone=${full}&text=${encodeURIComponent(message)}`;
  window.open(url, '_blank', 'noopener,noreferrer');
}

// Comprime imágenes seleccionadas a JPEG ligero (320px) en Data URL para que sincronicen entre Web y Android
export function compressAvatarFile(file: File, maxSize = 320): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const img = new Image();
      img.onload = () => {
        const scale = Math.min(1, maxSize / Math.max(img.width, img.height));
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement('canvas');
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext('2d');
        if (!ctx) return reject(new Error('Canvas context unavailable'));
        ctx.drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL('image/jpeg', 0.82));
      };
      img.onerror = reject;
      img.src = String(reader.result);
    };
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
}

function escapeCsv(val: string): string {
  const clean = (val || '').replace(/\r?\n/g, ' ').trim();
  if (clean.includes(',') || clean.includes('"') || clean.includes(';')) {
    return `"${clean.replace(/"/g, '""')}"`;
  }
  return clean;
}

function downloadTextFile(filename: string, content: string, mimeType: string): void {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}

export function exportVisitsCsvFile(visits: Visit[]): void {
  const header =
    'Fecha,Servicio,Miembros Adultos,Miembros Niños,Nuevos Adultos,Nuevos Niños,Total Miembros,Total Nuevos,Asistencia Total,Notas\r\n';
  const rows = [...visits]
    .sort((a, b) => b.date - a.date)
    .map((v) =>
      [
        formatShortDate(v.date),
        v.serviceName,
        String(v.memberAdultCount),
        String(v.memberChildCount),
        String(v.newVisitorAdultCount),
        String(v.newVisitorChildCount),
        String(totalMembersOf(v)),
        String(totalNewVisitorsOf(v)),
        String(totalAttendanceOf(v)),
        v.notes || '',
      ]
        .map(escapeCsv)
        .join(',')
    )
    .join('\r\n');
  downloadTextFile('Reporte_Asistencia.csv', '\uFEFF' + header + rows, 'text/csv;charset=utf-8');
}

export function exportDirectoryCsvFile(visitors: Visitor[]): void {
  const header =
    'Nombre,Tipo,Categoría,Teléfono,Correo,Dirección,Cumpleaños,Primera Visita,Cristiano,Iglesia Anterior,Notas\r\n';
  const rows = [...visitors]
    .sort((a, b) => a.name.localeCompare(b.name, 'es'))
    .map((p) =>
      [
        p.name,
        p.esMiembro ? 'Miembro' : 'Nueva Visita',
        p.isChild ? 'Niño/a' : 'Adulto',
        p.phoneNumber,
        p.email,
        p.address,
        p.birthday ? formatShortDate(p.birthday) : '',
        formatShortDate(p.firstVisitDate),
        p.isChristian ? 'Sí' : 'No',
        p.previousChurch,
        p.notes,
      ]
        .map(escapeCsv)
        .join(',')
    )
    .join('\r\n');
  downloadTextFile('Directorio_Personas.csv', '\uFEFF' + header + rows, 'text/csv;charset=utf-8');
}

export function openPrintableReport(title: string, churchName: string, subtitle: string, tableHtml: string): void {
  const win = window.open('', '_blank');
  if (!win) return;
  win.document.write(`<!DOCTYPE html>
  <html lang="es">
  <head>
    <meta charset="UTF-8" />
    <title>${title} - ${churchName}</title>
    <style>
      body { font-family: 'Inter', Arial, sans-serif; margin: 32px; color: #0f1d2e; }
      .banner { background: #0b63ce; color: white; padding: 20px 24px; border-radius: 12px; margin-bottom: 20px; }
      .banner h1 { margin: 4px 0; font-size: 20px; }
      .banner p { margin: 0; font-size: 12px; opacity: 0.9; }
      table { width: 100%; border-collapse: collapse; font-size: 12px; }
      th { background: #e2ecfc; color: #0f1d2e; text-align: left; padding: 10px; border-bottom: 2px solid #0b63ce; }
      td { padding: 9px 10px; border-bottom: 1px solid #e2e8f0; }
      tr:nth-child(even) td { background: #f8fafc; }
      .footer { margin-top: 24px; font-size: 11px; color: #64748b; display: flex; justify-content: space-between; border-top: 1px solid #cbd5e1; padding-top: 10px; }
    </style>
  </head>
  <body>
    <div class="banner">
      <p>${churchName}</p>
      <h1>${title}</h1>
      <p>${subtitle} • Emitido el ${formatShortDate(Date.now())}</p>
    </div>
    ${tableHtml}
    <div class="footer">
      <span>Generado con Visits 2.0</span>
      <span>${churchName}</span>
    </div>
    <script>window.onload = () => setTimeout(() => window.print(), 250);</script>
  </body>
  </html>`);
  win.document.close();
}
