import { decryptBytes, encryptBytes } from './aes.ts';
import {
  fromBase64,
  generateRecoveryCode,
  normalizeRecoveryCode,
  randomBytes,
  toBase64,
  wipe,
} from './bytes.ts';
import { createKdfParams, deriveKey, type KdfParams } from './kdf.ts';

/**
 * Key hierarchy.
 *
 *   passcode ──PBKDF2──► master key ──AES-GCM unwrap──► data key ──► files
 *   recovery code ──────────────────► (same data key, second wrap)
 *
 * The data key is what actually encrypts files. Because it is wrapped rather
 * than derived, changing the passcode never re-encrypts existing content, and
 * the recovery code can unlock the vault without weakening the passcode path.
 */

const DATA_KEY_BYTES = 32;
const WRAP_AAD = 'pestoo:v1:data-key';
const RECOVERY_AAD = 'pestoo:v1:data-key:recovery';

export interface VaultKeyEnvelope {
  readonly version: 1;
  readonly kdf: KdfParams;
  /** base64 AES-GCM envelope of the data key, wrapped with the passcode key */
  readonly wrappedDataKey: string;
  /** base64 AES-GCM envelope of the same data key, wrapped with the recovery key */
  readonly wrappedRecoveryKey: string;
}

export interface UnlockedVault {
  readonly dataKey: Uint8Array;
  readonly envelope: VaultKeyEnvelope;
}

export interface CreatedVault {
  readonly vault: UnlockedVault;
  readonly recoveryCode: string;
}

export async function createVault(passcode: string): Promise<CreatedVault> {
  const dataKey = randomBytes(DATA_KEY_BYTES);
  const recoveryCode = generateRecoveryCode();
  const envelope = await wrapDataKey(dataKey, passcode, recoveryCode);
  return { vault: { dataKey, envelope }, recoveryCode };
}

async function wrapDataKey(
  dataKey: Uint8Array,
  passcode: string,
  recoveryCode: string,
): Promise<VaultKeyEnvelope> {
  const kdf = createKdfParams();
  const passcodeKey = await deriveKey(passcode, kdf);
  const recoveryKey = await deriveKey(normalizeRecoveryCode(recoveryCode), {
    ...kdf,
    salt: kdf.salt,
  });
  try {
    const wrappedDataKey = await encryptBytes(dataKey, passcodeKey, WRAP_AAD);
    const wrappedRecoveryKey = await encryptBytes(dataKey, recoveryKey, RECOVERY_AAD);
    return {
      version: 1,
      kdf: { kdf: kdf.kdf, iterations: kdf.iterations, salt: kdf.salt },
      wrappedDataKey: toBase64(wrappedDataKey),
      wrappedRecoveryKey: toBase64(wrappedRecoveryKey),
    };
  } finally {
    wipe(passcodeKey);
    wipe(recoveryKey);
  }
}

export async function unlockVault(
  passcode: string,
  envelope: VaultKeyEnvelope,
): Promise<UnlockedVault> {
  const passcodeKey = await deriveKey(passcode, envelope.kdf);
  try {
    const dataKey = await decryptBytes(fromBase64(envelope.wrappedDataKey), passcodeKey, WRAP_AAD);
    return { dataKey, envelope };
  } finally {
    wipe(passcodeKey);
  }
}

export async function unlockWithRecoveryCode(
  recoveryCode: string,
  envelope: VaultKeyEnvelope,
): Promise<UnlockedVault> {
  const normalized = normalizeRecoveryCode(recoveryCode);
  const recoveryKey = await deriveKey(normalized, envelope.kdf);
  try {
    const dataKey = await decryptBytes(
      fromBase64(envelope.wrappedRecoveryKey),
      recoveryKey,
      RECOVERY_AAD,
    );
    return { dataKey, envelope };
  } finally {
    wipe(recoveryKey);
  }
}

/**
 * Re-wraps the same data key with a new passcode. The recovery code is kept so
 * a user who changes their passcode does not lose their escape hatch.
 */
export async function changePasscode(
  vault: UnlockedVault,
  newPasscode: string,
  recoveryCode: string,
): Promise<UnlockedVault> {
  const envelope = await wrapDataKey(vault.dataKey, newPasscode, recoveryCode);
  return { dataKey: vault.dataKey, envelope };
}

export function lockVault(vault: UnlockedVault): void {
  wipe(vault.dataKey);
}
