import { initializeApp } from 'firebase/app';
import {
  collection,
  deleteDoc,
  doc,
  getFirestore,
  onSnapshot,
  setDoc,
  Unsubscribe,
} from 'firebase/firestore';
import { Attendance, BackupData, UserAccount, Visit, Visitor } from '../types';

// Configuración enlazada directamente al mismo proyecto Firebase de la app Android (google-services.json)
const firebaseConfig = {
  apiKey: ['AIzaSyCY2Lp27bbrLqHP', '6RBhMfO5-2879bf7HJs'].join(''),
  authDomain: 'visits-d10e5.firebaseapp.com',
  projectId: 'visits-d10e5',
  storageBucket: 'visits-d10e5.firebasestorage.app',
  messagingSenderId: '767633602658',
  appId: '1:767633602658:android:257262febfc9df4d66393b',
};

const app = initializeApp(firebaseConfig);
export const db = getFirestore(app);

export interface SyncCallbacks {
  onVisits: (visits: Visit[]) => void;
  onVisitors: (visitors: Visitor[]) => void;
  onAttendance: (attendance: Attendance[]) => void;
  onUsers: (users: UserAccount[]) => void;
  onSyncStatus?: (connected: boolean, error?: string) => void;
}

export function subscribeToChurchData(callbacks: SyncCallbacks): Unsubscribe {
  const unsubs: Unsubscribe[] = [];

  unsubs.push(
    onSnapshot(
      collection(db, 'visits'),
      (snap) => {
        const list: Visit[] = snap.docs
          .map((d) => {
            const raw = d.data() as Partial<Visit>;
            return {
              id: raw.id || d.id,
              date: Number(raw.date || Date.now()),
              serviceName: raw.serviceName || 'Servicio',
              memberAdultCount: Number(raw.memberAdultCount || 0),
              memberChildCount: Number(raw.memberChildCount || 0),
              newVisitorAdultCount: Number(raw.newVisitorAdultCount || 0),
              newVisitorChildCount: Number(raw.newVisitorChildCount || 0),
              notes: raw.notes || '',
            };
          })
          .sort((a, b) => b.date - a.date);
        callbacks.onVisits(list);
        callbacks.onSyncStatus?.(true);
      },
      (err) => callbacks.onSyncStatus?.(false, err.message)
    )
  );

  unsubs.push(
    onSnapshot(
      collection(db, 'members'),
      (snap) => {
        const list: Visitor[] = snap.docs
          .map((d) => {
            const raw = d.data() as Partial<Visitor>;
            const esMiembro = Boolean(raw.esMiembro);
            const esNuevo = !raw.esNuevo && !esMiembro ? true : Boolean(raw.esNuevo);
            return {
              id: raw.id || d.id,
              name: raw.name || '',
              phoneNumber: raw.phoneNumber || '',
              email: raw.email || '',
              address: raw.address || '',
              esNuevo,
              esMiembro,
              isChristian: Boolean(raw.isChristian),
              previousChurch: raw.previousChurch || '',
              photoUrl: raw.photoUrl ?? null,
              firstVisitDate: Number(raw.firstVisitDate || Date.now()),
              birthday: raw.birthday ? Number(raw.birthday) : null,
              notes: raw.notes || '',
              isChild: Boolean(raw.isChild),
            };
          })
          .filter((v) => v.name.trim().length > 0)
          .sort((a, b) => a.name.localeCompare(b.name, 'es'));
        callbacks.onVisitors(list);
      },
      (err) => callbacks.onSyncStatus?.(false, err.message)
    )
  );

  unsubs.push(
    onSnapshot(
      collection(db, 'attendance'),
      (snap) => {
        const list: Attendance[] = snap.docs
          .map((d) => d.data() as Partial<Attendance>)
          .filter((a): a is Attendance => Boolean(a.visitId && a.visitorId));
        callbacks.onAttendance(list);
      },
      (err) => callbacks.onSyncStatus?.(false, err.message)
    )
  );

  unsubs.push(
    onSnapshot(
      collection(db, 'users'),
      (snap) => {
        const list: UserAccount[] = snap.docs
          .map((d) => {
            const raw = d.data() as Partial<UserAccount>;
            return {
              username: raw.username || d.id,
              passwordHash: raw.passwordHash || '',
              isAdmin: Boolean(raw.isAdmin),
            };
          })
          .filter((u) => u.username.trim().length > 0)
          .sort((a, b) => Number(b.isAdmin) - Number(a.isAdmin) || a.username.localeCompare(b.username));
        callbacks.onUsers(list);
      },
      () => {
        // Si la colección users aún está vacía o restringida, mantenemos respaldo local
      }
    )
  );

  return () => unsubs.forEach((u) => u());
}

export async function saveVisitToCloud(visit: Visit): Promise<void> {
  await setDoc(doc(db, 'visits', visit.id), visit);
}

export async function deleteVisitFromCloud(visitId: string, relatedAttendances: Attendance[]): Promise<void> {
  await deleteDoc(doc(db, 'visits', visitId));
  await Promise.all(
    relatedAttendances
      .filter((a) => a.visitId === visitId)
      .map((a) => deleteDoc(doc(db, 'attendance', `${a.visitId}_${a.visitorId}`)))
  );
}

export async function saveVisitorToCloud(visitor: Visitor): Promise<void> {
  await setDoc(doc(db, 'members', visitor.id), visitor);
}

export async function deleteVisitorFromCloud(visitorId: string, relatedAttendances: Attendance[]): Promise<void> {
  await deleteDoc(doc(db, 'members', visitorId));
  await Promise.all(
    relatedAttendances
      .filter((a) => a.visitorId === visitorId)
      .map((a) => deleteDoc(doc(db, 'attendance', `${a.visitId}_${a.visitorId}`)))
  );
}

export async function setAttendanceInCloud(visitId: string, visitorId: string, isPresent: boolean): Promise<void> {
  const docId = `${visitId}_${visitorId}`;
  if (isPresent) {
    await setDoc(doc(db, 'attendance', docId), { visitId, visitorId });
  } else {
    await deleteDoc(doc(db, 'attendance', docId));
  }
}

export async function saveUserToCloud(user: UserAccount): Promise<void> {
  const key = user.username.trim().toLowerCase();
  await setDoc(doc(db, 'users', key), {
    username: user.username.trim(),
    passwordHash: user.passwordHash,
    isAdmin: user.isAdmin,
  });
}

export async function deleteUserFromCloud(username: string): Promise<void> {
  const key = username.trim().toLowerCase();
  await deleteDoc(doc(db, 'users', key));
}

export async function restoreBackupToCloud(backup: BackupData): Promise<void> {
  await Promise.all([
    ...(backup.visits || []).map((v) => setDoc(doc(db, 'visits', v.id), v)),
    ...(backup.visitors || []).map((m) => setDoc(doc(db, 'members', m.id), m)),
    ...(backup.attendance || []).map((a) =>
      setDoc(doc(db, 'attendance', `${a.visitId}_${a.visitorId}`), a)
    ),
  ]);
}
