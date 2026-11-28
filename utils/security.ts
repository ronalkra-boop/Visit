// Hash PBKDF2-HMAC-SHA256 100% compatible con PasswordHasher.kt de la aplicación Android

const PREFIX = 'pbkdf2$';
const ITERATIONS = 32000;
const KEY_BITS = 256;

function bytesToBase64(bytes: Uint8Array): string {
  let binary = '';
  for (let i = 0; i < bytes.byteLength; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary);
}

function base64ToBytes(b64: string): Uint8Array {
  const binary = atob(b64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

async function derivePbkdf2(password: string, salt: Uint8Array, iterations: number): Promise<Uint8Array> {
  const enc = new TextEncoder();
  const baseKey = await crypto.subtle.importKey(
    'raw',
    enc.encode(password),
    { name: 'PBKDF2' },
    false,
    ['deriveBits']
  );
  const bits = await crypto.subtle.deriveBits(
    {
      name: 'PBKDF2',
      salt: salt as BufferSource,
      iterations,
      hash: 'SHA-256',
    },
    baseKey,
    KEY_BITS
  );
  return new Uint8Array(bits);
}

export function isPasswordHashed(stored: string): boolean {
  return stored.startsWith(PREFIX);
}

export async function hashPassword(password: string): Promise<string> {
  const salt = crypto.getRandomValues(new Uint8Array(16));
  const derived = await derivePbkdf2(password, salt, ITERATIONS);
  return `${PREFIX}${ITERATIONS}$${bytesToBase64(salt)}$${bytesToBase64(derived)}`;
}

export async function verifyPassword(password: string, storedValue: string): Promise<boolean> {
  if (!isPasswordHashed(storedValue)) {
    return storedValue === password;
  }
  const parts = storedValue.slice(PREFIX.length).split('$');
  if (parts.length !== 3) return false;
  const iterations = Number(parts[0]);
  if (!iterations) return false;
  try {
    const salt = base64ToBytes(parts[1]);
    const expected = base64ToBytes(parts[2]);
    const actual = await derivePbkdf2(password, salt, iterations);
    if (actual.length !== expected.length) return false;
    let diff = 0;
    for (let i = 0; i < actual.length; i++) {
      diff |= actual[i] ^ expected[i];
    }
    return diff === 0;
  } catch {
    return false;
  }
}
