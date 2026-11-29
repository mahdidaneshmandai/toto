import JSZip from 'jszip';
import {
  Bird,
  BreedingEvent,
  BreedingEventType,
  CareLog,
  CareType,
  CompletionStatus,
  DatabaseSnapshot,
  Gender,
  MedTimeSlot,
  Medication,
  Reminder,
  ReminderCompletion,
  ReminderKind,
  RepeatType,
  TrainingSession,
  VetOrder,
  VetOrderCategory,
  VetVisit,
  VocabularyItem,
  WeightEntry,
} from '../types/models';
import { InputSanitizer } from '../utils/sanitizer';

const LEGACY_JSON_VERSION = 2;
const ZIP_BACKUP_VERSION = 3;
const BACKUP_FORMAT = 'parrotyar-backup';
const MAX_JSON_CHARS = 8 * 1024 * 1024;
const MAX_ENTRY_BYTES = 6 * 1024 * 1024;
const MAX_TOTAL_BYTES = 32 * 1024 * 1024;
const MAX_ZIP_ENTRIES = 500;
const MAX_TABLE_ROWS = 25_000;
const SAFE_PHOTO_ENTRY_REGEX = /^photos\/[A-Za-z0-9_.-]{1,120}\.(jpg|jpeg|png)$/;

function safeIdForPath(rawId: string): string {
  const clean = rawId.replace(/[^A-Za-z0-9_-]/g, '_').slice(0, 64);
  return clean || 'item';
}

function base64ToUint8Array(base64: string): Uint8Array {
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

function uint8ArrayToBase64(bytes: Uint8Array): string {
  let binary = '';
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    const slice = bytes.subarray(i, i + chunk);
    binary += String.fromCharCode(...slice);
  }
  return btoa(binary);
}

async function sha256Hex(bytes: Uint8Array): Promise<string> {
  const copy = new Uint8Array(bytes.byteLength);
  copy.set(bytes);
  const hashBuffer = await crypto.subtle.digest('SHA-256', copy.buffer);
  const hashArray = Array.from(new Uint8Array(hashBuffer));
  return hashArray.map((b) => b.toString(16).padStart(2, '0')).join('');
}

function isZipArchive(bytes: Uint8Array): boolean {
  return (
    bytes.length >= 4 &&
    bytes[0] === 0x50 &&
    bytes[1] === 0x4b &&
    bytes[2] === 0x03 &&
    bytes[3] === 0x04
  );
}

function hasUnsafePathSyntax(name: string): boolean {
  if (!name || !name.trim()) return true;
  if (
    name.includes('..') ||
    name.startsWith('/') ||
    name.startsWith('./') ||
    name.includes('\\') ||
    name.includes(':') ||
    name.includes('->') ||
    name.includes('\u0000')
  ) {
    return true;
  }
  for (let i = 0; i < name.length; i++) {
    const code = name.charCodeAt(i);
    if (code < 0x20 || code === 0x7f) return true;
  }
  return false;
}

function isSafeZipEntryName(name: string): boolean {
  if (hasUnsafePathSyntax(name)) return false;
  if (name.split('/').some((seg) => !seg || seg === '.' || seg === '..')) return false;
  return name === 'manifest.json' || name === 'data.json' || SAFE_PHOTO_ENTRY_REGEX.test(name);
}

function writePhotoField(
  target: Record<string, unknown>,
  photoValue: string | null | undefined,
  photoPath: string,
  extractedPhotos: Map<string, Uint8Array> | null
): void {
  if (!photoValue || !photoValue.trim()) return;
  if (extractedPhotos && photoValue.includes('base64,')) {
    try {
      const b64 = photoValue.split('base64,')[1];
      const rawBytes = base64ToUint8Array(b64);
      if (rawBytes.length > 0 && rawBytes.length <= MAX_ENTRY_BYTES) {
        extractedPhotos.set(photoPath, rawBytes);
        target.photoRef = photoPath;
        return;
      }
    } catch {
      // Fallback to inline photo string
    }
  }
  target.photo = photoValue;
}

function resolvePhotoField(
  obj: Record<string, unknown>,
  extractedPhotos: Map<string, Uint8Array>
): string | null {
  const ref = typeof obj.photoRef === 'string' && obj.photoRef.trim() ? obj.photoRef : null;
  if (ref) {
    if (!isSafeZipEntryName(ref) || !SAFE_PHOTO_ENTRY_REGEX.test(ref)) {
      throw new Error('ارجاع تصویر نامعتبر در فایل پشتیبان.');
    }
    const bytes = extractedPhotos.get(ref);
    if (bytes && bytes.length > 0) {
      const mime = ref.endsWith('.png') ? 'image/png' : 'image/jpeg';
      return `data:${mime};base64,${uint8ArrayToBase64(bytes)}`;
    }
  }
  return typeof obj.photo === 'string' && obj.photo.trim() ? obj.photo : null;
}

function optStr(obj: Record<string, unknown>, key: string): string | null {
  const v = obj[key];
  return typeof v === 'string' && v.trim() ? v : null;
}

function enumVal<T extends Record<string, string>>(
  enumObj: T,
  raw: unknown,
  fallback: T[keyof T]
): T[keyof T] {
  if (typeof raw === 'string' && Object.values(enumObj).includes(raw)) {
    return raw as T[keyof T];
  }
  return fallback;
}

function buildBackupJson(
  snap: DatabaseSnapshot,
  version: number,
  extractedPhotos: Map<string, Uint8Array> | null
): string {
  const birds = snap.birds.map((b) => {
    const obj: Record<string, unknown> = {
      id: b.id,
      name: b.name,
      speciesId: b.speciesId,
      gender: b.gender,
      createdAt: b.createdAt,
    };
    if (b.birthday) obj.birthday = b.birthday;
    if (b.adoptionDate) obj.adoptionDate = b.adoptionDate;
    writePhotoField(obj, b.photo, `photos/bird_${safeIdForPath(b.id)}.jpg`, extractedPhotos);
    if (b.cageNote) obj.cageNote = b.cageNote;
    if (b.notes) obj.notes = b.notes;
    return obj;
  });

  const weights = snap.weights.map((w) => {
    const obj: Record<string, unknown> = {
      id: w.id,
      birdId: w.birdId,
      grams: w.grams,
      date: w.date,
      createdAt: w.createdAt,
    };
    if (w.note) obj.note = w.note;
    return obj;
  });

  const careLogs = snap.careLogs.map((c) => {
    const obj: Record<string, unknown> = {
      id: c.id,
      birdId: c.birdId,
      date: c.date,
      type: c.type,
      createdAt: c.createdAt,
    };
    if (c.note) obj.note = c.note;
    writePhotoField(obj, c.photo, `photos/care_${safeIdForPath(c.id)}.jpg`, extractedPhotos);
    return obj;
  });

  const reminders = snap.reminders.map((r) => {
    const obj: Record<string, unknown> = {
      id: r.id,
      kind: r.kind,
      title: r.title,
      time: r.time,
      startDate: r.startDate,
      repeat: r.repeat,
      weekdays: r.weekdays,
      active: r.active,
      createdAt: r.createdAt,
    };
    if (r.birdId) obj.birdId = r.birdId;
    return obj;
  });

  const reminderCompletions = snap.completions.map((c) => {
    const obj: Record<string, unknown> = {
      id: c.id,
      reminderId: c.reminderId,
      occurrenceDate: c.occurrenceDate,
      status: c.status,
      createdAt: c.createdAt,
    };
    if (c.snoozeUntil !== null && c.snoozeUntil !== undefined) obj.snoozeUntil = c.snoozeUntil;
    return obj;
  });

  const vetVisits = snap.vetVisits.map((v) => {
    const obj: Record<string, unknown> = {
      id: v.id,
      birdId: v.birdId,
      date: v.date,
      reason: v.reason,
      createdAt: v.createdAt,
    };
    if (v.clinic) obj.clinic = v.clinic;
    if (v.vetName) obj.vetName = v.vetName;
    if (v.clinicPhone) obj.clinicPhone = v.clinicPhone;
    if (v.weightAtVisitGrams !== null && v.weightAtVisitGrams !== undefined) {
      obj.weightAtVisitGrams = v.weightAtVisitGrams;
    }
    if (v.testsPerformed) obj.testsPerformed = v.testsPerformed;
    if (v.diagnosis) obj.diagnosis = v.diagnosis;
    if (v.treatment) obj.treatment = v.treatment;
    if (v.vetOrders) obj.vetOrders = v.vetOrders;
    if (v.cost !== null && v.cost !== undefined) obj.cost = v.cost;
    if (v.notes) obj.notes = v.notes;
    if (v.nextVisitDate) obj.nextVisitDate = v.nextVisitDate;
    return obj;
  });

  const vetOrders = snap.vetOrders.map((vo) => {
    const obj: Record<string, unknown> = {
      id: vo.id,
      birdId: vo.birdId,
      instruction: vo.instruction,
      category: vo.category,
      completed: vo.completed,
      createdAt: vo.createdAt,
    };
    if (vo.visitId) obj.visitId = vo.visitId;
    if (vo.dueDate) obj.dueDate = vo.dueDate;
    return obj;
  });

  const medications = snap.medications.map((m) => {
    const obj: Record<string, unknown> = {
      id: m.id,
      birdId: m.birdId,
      name: m.name,
      times: m.times,
      startDate: m.startDate,
      createdAt: m.createdAt,
    };
    if (m.dose) obj.dose = m.dose;
    if (m.endDate) obj.endDate = m.endDate;
    if (m.notes) obj.notes = m.notes;
    return obj;
  });

  const trainingSessions = snap.training.map((t) => {
    const obj: Record<string, unknown> = {
      id: t.id,
      birdId: t.birdId,
      date: t.date,
      minutes: t.minutes,
      skill: t.skill,
      rating: t.rating,
      createdAt: t.createdAt,
    };
    if (t.note) obj.note = t.note;
    return obj;
  });

  const vocabulary = snap.vocabulary.map((v) => {
    const obj: Record<string, unknown> = {
      id: v.id,
      birdId: v.birdId,
      word: v.word,
      learnedDate: v.learnedDate,
      createdAt: v.createdAt,
    };
    if (v.note) obj.note = v.note;
    return obj;
  });

  const breedingEvents = snap.breeding.map((b) => {
    const obj: Record<string, unknown> = {
      id: b.id,
      birdId: b.birdId,
      date: b.date,
      type: b.type,
      createdAt: b.createdAt,
    };
    if (b.count !== null && b.count !== undefined) obj.count = b.count;
    if (b.note) obj.note = b.note;
    return obj;
  });

  return JSON.stringify(
    {
      version,
      app: 'ParrotYar',
      exportedAt: Date.now(),
      tables: {
        birds,
        weights,
        careLogs,
        reminders,
        reminderCompletions,
        vetVisits,
        vetOrders,
        medications,
        trainingSessions,
        vocabulary,
        breedingEvents,
      },
    },
    null,
    2
  );
}

function asArray(val: unknown): Record<string, unknown>[] {
  if (val === undefined || val === null) return [];
  if (!Array.isArray(val)) throw new Error('ساختار جدول در فایل پشتیبان نادرست است.');
  if (val.length > MAX_TABLE_ROWS) throw new Error('تعداد ردیف‌های جدول پشتیبان بیش از حد مجاز است.');
  return val as Record<string, unknown>[];
}

export const BackupService = {
  exportJson(snap: DatabaseSnapshot): string {
    return buildBackupJson(snap, LEGACY_JSON_VERSION, null);
  },

  async exportZipBytes(snap: DatabaseSnapshot): Promise<Uint8Array> {
    const extractedPhotos = new Map<string, Uint8Array>();
    const dataJson = buildBackupJson(snap, ZIP_BACKUP_VERSION, extractedPhotos);
    const dataBytes = new TextEncoder().encode(dataJson);
    const hashHex = await sha256Hex(dataBytes);

    const manifest = {
      format: BACKUP_FORMAT,
      version: ZIP_BACKUP_VERSION,
      app: 'ParrotYar',
      exportedAt: Date.now(),
      sha256: hashHex,
      counts: {
        birds: snap.birds.length,
        weights: snap.weights.length,
        careLogs: snap.careLogs.length,
        reminders: snap.reminders.length,
        reminderCompletions: snap.completions.length,
        vetVisits: snap.vetVisits.length,
        vetOrders: snap.vetOrders.length,
        medications: snap.medications.length,
        trainingSessions: snap.training.length,
        vocabulary: snap.vocabulary.length,
        breedingEvents: snap.breeding.length,
        photos: extractedPhotos.size,
      },
    };

    const zip = new JSZip();
    zip.file('manifest.json', JSON.stringify(manifest, null, 2));
    zip.file('data.json', dataBytes);
    for (const [entryName, imgBytes] of extractedPhotos.entries()) {
      zip.file(entryName, imgBytes);
    }

    return zip.generateAsync({ type: 'uint8array', compression: 'DEFLATE' });
  },

  parseAndValidate(
    jsonText: string,
    extractedPhotos: Map<string, Uint8Array> = new Map()
  ): DatabaseSnapshot {
    if (jsonText.length > MAX_JSON_CHARS) {
      throw new Error('حجم فایل پشتیبان بیش از حد مجاز است.');
    }
    const root = JSON.parse(jsonText) as Record<string, unknown>;
    const version = typeof root.version === 'number' ? root.version : -1;
    if (version < 1 || version > ZIP_BACKUP_VERSION) {
      throw new Error('نسخه فایل پشتیبان معتبر نیست.');
    }
    const tables = root.tables as Record<string, unknown> | undefined;
    if (!tables || typeof tables !== 'object') {
      throw new Error('ساختار فایل پشتیبان نادرست است.');
    }

    if (!Array.isArray(tables.birds)) {
      throw new Error('جدول پرنده‌ها در فایل یافت نشد.');
    }
    const birdsArr = asArray(tables.birds);

    const birds: Bird[] = birdsArr.map((o) => {
      const name = InputSanitizer.sanitizeSingleLine(String(o.name ?? ''), 80);
      if (!name) throw new Error('نام پرنده نمی‌تواند خالی باشد.');
      const birthdayRaw = optStr(o, 'birthday');
      const adoptionRaw = optStr(o, 'adoptionDate');
      return {
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 80),
        name,
        speciesId: InputSanitizer.sanitizeSingleLine(String(o.speciesId ?? ''), 60),
        gender: enumVal(Gender, o.gender, Gender.UNKNOWN),
        birthday: birthdayRaw && InputSanitizer.isValidIsoDate(birthdayRaw) ? birthdayRaw : null,
        adoptionDate:
          adoptionRaw && InputSanitizer.isValidIsoDate(adoptionRaw) ? adoptionRaw : null,
        photo: resolvePhotoField(o, extractedPhotos),
        cageNote: optStr(o, 'cageNote')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'cageNote'), 300)
          : null,
        notes: optStr(o, 'notes')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'notes'), 1000)
          : null,
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      };
    });

    const validBirdIds = new Set(birds.map((b) => b.id));

    const weights: WeightEntry[] = asArray(tables.weights).map((o) => {
      const grams = Number(o.grams);
      const date = String(o.date ?? '');
      const birdId = InputSanitizer.sanitizeSingleLine(String(o.birdId ?? ''), 80);
      if (!validBirdIds.has(birdId)) throw new Error('رکورد وزن به پرنده نامعتبر ارجاع دارد.');
      if (!Number.isFinite(grams) || grams < 1 || grams > 3000) {
        throw new Error('مقدار وزن نامعتبر در فایل پشتیبان.');
      }
      if (!InputSanitizer.isValidIsoDate(date)) throw new Error('تاریخ نامعتبر در رکورد وزن.');
      return {
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 80),
        birdId,
        grams,
        date,
        note: optStr(o, 'note') ? InputSanitizer.sanitizeSingleLine(optStr(o, 'note'), 240) : null,
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      };
    });

    const careLogs: CareLog[] = asArray(tables.careLogs).map((o) => {
      const date = String(o.date ?? '');
      const birdId = InputSanitizer.sanitizeSingleLine(String(o.birdId ?? ''), 80);
      if (!validBirdIds.has(birdId)) throw new Error('رکورد مراقبت به پرنده نامعتبر ارجاع دارد.');
      if (!InputSanitizer.isValidIsoDate(date)) throw new Error('تاریخ نامعتبر در ثبت روزانه.');
      return {
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 80),
        birdId,
        date,
        type: enumVal(CareType, o.type, CareType.FED),
        note: optStr(o, 'note')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'note'), 500)
          : null,
        photo: resolvePhotoField(o, extractedPhotos),
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      };
    });

    const reminders: Reminder[] = asArray(tables.reminders).map((o) => {
      const startDate = String(o.startDate ?? '');
      const rawBirdId = optStr(o, 'birdId');
      const birdId = rawBirdId ? InputSanitizer.sanitizeSingleLine(rawBirdId, 80) : null;
      if (birdId && !validBirdIds.has(birdId)) {
        throw new Error('یادآور به پرنده نامعتبر ارجاع دارد.');
      }
      if (!InputSanitizer.isValidIsoDate(startDate)) throw new Error('تاریخ نامعتبر در یادآور.');
      const weekdays = Array.isArray(o.weekdays)
        ? o.weekdays.map(Number).filter((d) => Number.isInteger(d) && d >= 0 && d <= 6)
        : [];
      return {
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 80),
        birdId,
        kind: enumVal(ReminderKind, o.kind, ReminderKind.CUSTOM),
        title: InputSanitizer.sanitizeSingleLine(String(o.title ?? ''), 120),
        time: InputSanitizer.sanitizeSingleLine(String(o.time ?? ''), 10),
        startDate,
        repeat: enumVal(RepeatType, o.repeat, RepeatType.DAILY),
        weekdays,
        active: typeof o.active === 'boolean' ? o.active : true,
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      };
    });

    const validReminderIds = new Set(reminders.map((r) => r.id));

    const completions: ReminderCompletion[] = [];
    for (const o of asArray(tables.reminderCompletions)) {
      const reminderId = InputSanitizer.sanitizeSingleLine(String(o.reminderId ?? ''), 80);
      if (!validReminderIds.has(reminderId)) continue;
      completions.push({
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 120),
        reminderId,
        occurrenceDate: String(o.occurrenceDate ?? ''),
        status: enumVal(CompletionStatus, o.status, CompletionStatus.DONE),
        snoozeUntil: typeof o.snoozeUntil === 'number' ? o.snoozeUntil : null,
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      });
    }

    const vetVisits: VetVisit[] = asArray(tables.vetVisits).map((o) => {
      const visitDate = String(o.date ?? '');
      const birdId = InputSanitizer.sanitizeSingleLine(String(o.birdId ?? ''), 80);
      if (!validBirdIds.has(birdId)) throw new Error('سابقه ویزیت به پرنده نامعتبر ارجاع دارد.');
      if (!InputSanitizer.isValidIsoDate(visitDate)) {
        throw new Error('تاریخ نامعتبر در سابقه ویزیت.');
      }
      const rawWt =
        typeof o.weightAtVisitGrams === 'number' &&
        o.weightAtVisitGrams >= 1 &&
        o.weightAtVisitGrams <= 3000
          ? o.weightAtVisitGrams
          : null;
      const nextVisitRaw = optStr(o, 'nextVisitDate');
      return {
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 80),
        birdId,
        date: visitDate,
        clinic: optStr(o, 'clinic')
          ? InputSanitizer.sanitizeSingleLine(optStr(o, 'clinic'), 120)
          : null,
        vetName: optStr(o, 'vetName')
          ? InputSanitizer.sanitizeSingleLine(optStr(o, 'vetName'), 120)
          : null,
        clinicPhone: optStr(o, 'clinicPhone')
          ? InputSanitizer.sanitizeSingleLine(optStr(o, 'clinicPhone'), 32)
          : null,
        weightAtVisitGrams: rawWt,
        reason: InputSanitizer.sanitizeSingleLine(String(o.reason ?? ''), 160),
        testsPerformed: optStr(o, 'testsPerformed')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'testsPerformed'), 500)
          : null,
        diagnosis: optStr(o, 'diagnosis')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'diagnosis'), 500)
          : null,
        treatment: optStr(o, 'treatment')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'treatment'), 500)
          : null,
        vetOrders: optStr(o, 'vetOrders')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'vetOrders'), 800)
          : null,
        cost: typeof o.cost === 'number' ? Math.max(0, Math.trunc(o.cost)) : null,
        notes: optStr(o, 'notes')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'notes'), 600)
          : null,
        nextVisitDate:
          nextVisitRaw && InputSanitizer.isValidIsoDate(nextVisitRaw) ? nextVisitRaw : null,
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      };
    });

    const validVisitIds = new Set(vetVisits.map((v) => v.id));

    const vetOrders: VetOrder[] = asArray(tables.vetOrders).map((o) => {
      const birdId = InputSanitizer.sanitizeSingleLine(String(o.birdId ?? ''), 80);
      if (!validBirdIds.has(birdId)) throw new Error('دستور دامپزشک به پرنده نامعتبر ارجاع دارد.');
      const rawVisitId = optStr(o, 'visitId')
        ? InputSanitizer.sanitizeSingleLine(optStr(o, 'visitId'), 80)
        : null;
      const dueRaw = optStr(o, 'dueDate');
      return {
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 80),
        birdId,
        visitId: rawVisitId && validVisitIds.has(rawVisitId) ? rawVisitId : null,
        instruction: InputSanitizer.sanitizeMultiline(String(o.instruction ?? ''), 400),
        category: enumVal(VetOrderCategory, o.category, VetOrderCategory.GENERAL),
        dueDate: dueRaw && InputSanitizer.isValidIsoDate(dueRaw) ? dueRaw : null,
        completed: Boolean(o.completed),
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      };
    });

    const medications: Medication[] = asArray(tables.medications).map((o) => {
      const birdId = InputSanitizer.sanitizeSingleLine(String(o.birdId ?? ''), 80);
      if (!validBirdIds.has(birdId)) throw new Error('دارو به پرنده نامعتبر ارجاع دارد.');
      const times = Array.isArray(o.times)
        ? o.times
            .map((t) => enumVal(MedTimeSlot, t, MedTimeSlot.MORNING))
            .filter((v, i, arr) => arr.indexOf(v) === i)
        : [];
      const endRaw = optStr(o, 'endDate');
      return {
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 80),
        birdId,
        name: InputSanitizer.sanitizeSingleLine(String(o.name ?? ''), 120),
        dose: optStr(o, 'dose') ? InputSanitizer.sanitizeSingleLine(optStr(o, 'dose'), 120) : null,
        times,
        startDate: String(o.startDate ?? ''),
        endDate: endRaw && InputSanitizer.isValidIsoDate(endRaw) ? endRaw : null,
        notes: optStr(o, 'notes')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'notes'), 500)
          : null,
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      };
    });

    const training: TrainingSession[] = asArray(tables.trainingSessions).map((o) => {
      const birdId = InputSanitizer.sanitizeSingleLine(String(o.birdId ?? ''), 80);
      if (!validBirdIds.has(birdId)) throw new Error('جلسه آموزش به پرنده نامعتبر ارجاع دارد.');
      const minutes = Math.min(600, Math.max(1, Math.trunc(Number(o.minutes) || 1)));
      const rating = Math.min(5, Math.max(1, Math.trunc(Number(o.rating) || 1)));
      return {
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 80),
        birdId,
        date: String(o.date ?? ''),
        minutes,
        skill: InputSanitizer.sanitizeSingleLine(String(o.skill ?? ''), 120),
        rating,
        note: optStr(o, 'note')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'note'), 400)
          : null,
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      };
    });

    const vocabulary: VocabularyItem[] = asArray(tables.vocabulary).map((o) => {
      const birdId = InputSanitizer.sanitizeSingleLine(String(o.birdId ?? ''), 80);
      if (!validBirdIds.has(birdId)) throw new Error('واژه به پرنده نامعتبر ارجاع دارد.');
      return {
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 80),
        birdId,
        word: InputSanitizer.sanitizeSingleLine(String(o.word ?? ''), 80),
        learnedDate: String(o.learnedDate ?? ''),
        note: optStr(o, 'note') ? InputSanitizer.sanitizeSingleLine(optStr(o, 'note'), 240) : null,
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      };
    });

    const breeding: BreedingEvent[] = asArray(tables.breedingEvents).map((o) => {
      const birdId = InputSanitizer.sanitizeSingleLine(String(o.birdId ?? ''), 80);
      if (!validBirdIds.has(birdId)) throw new Error('رویداد تولیدمثل به پرنده نامعتبر ارجاع دارد.');
      const count =
        typeof o.count === 'number' ? Math.min(50, Math.max(0, Math.trunc(o.count))) : null;
      return {
        id: InputSanitizer.sanitizeSingleLine(String(o.id ?? ''), 80),
        birdId,
        date: String(o.date ?? ''),
        type: enumVal(BreedingEventType, o.type, BreedingEventType.EGG_LAID),
        count,
        note: optStr(o, 'note')
          ? InputSanitizer.sanitizeMultiline(optStr(o, 'note'), 400)
          : null,
        createdAt: typeof o.createdAt === 'number' ? o.createdAt : Date.now(),
      };
    });

    return {
      birds,
      weights,
      careLogs,
      reminders,
      completions,
      vetVisits,
      medications,
      training,
      vocabulary,
      breeding,
      vetOrders,
    };
  },

  async parseBackupBytes(bytes: Uint8Array): Promise<DatabaseSnapshot> {
    if (!bytes || bytes.length === 0) throw new Error('فایل پشتیبان خالی است.');
    if (bytes.length > MAX_TOTAL_BYTES) throw new Error('حجم فایل پشتیبان بیش از حد مجاز است.');

    if (!isZipArchive(bytes)) {
      const jsonText = new TextDecoder('utf-8').decode(bytes);
      return BackupService.parseAndValidate(jsonText);
    }

    const zip = await JSZip.loadAsync(bytes);
    const entryNames = Object.keys(zip.files);
    if (entryNames.length === 0) throw new Error('بسته پشتیبان خالی است.');
    if (entryNames.length > MAX_ZIP_ENTRIES) {
      throw new Error('تعداد فایل‌های داخل بسته پشتیبان غیرمجاز است.');
    }

    let manifestBytes: Uint8Array | null = null;
    let dataJsonBytes: Uint8Array | null = null;
    const photos = new Map<string, Uint8Array>();
    let totalBytesRead = 0;

    for (const name of entryNames) {
      const entry = zip.files[name];
      if (entry.dir) {
        if (hasUnsafePathSyntax(name) || name !== 'photos/') {
          throw new Error('مسیر پوشه نامعتبر در فایل پشتیبان شناسایی شد.');
        }
        continue;
      }
      if (!isSafeZipEntryName(name)) {
        throw new Error('مسیر نامعتبر در فایل پشتیبان شناسایی شد.');
      }

      const content = await entry.async('uint8array');
      if (content.length > MAX_ENTRY_BYTES) {
        throw new Error('حجم یکی از فایل‌های بسته پشتیبان بیش از حد مجاز است.');
      }
      totalBytesRead += content.length;
      if (totalBytesRead > MAX_TOTAL_BYTES) {
        throw new Error('حجم کل محتوای بسته پشتیبان بیش از حد مجاز است.');
      }

      if (name === 'manifest.json') {
        manifestBytes = content;
      } else if (name === 'data.json') {
        dataJsonBytes = content;
      } else if (SAFE_PHOTO_ENTRY_REGEX.test(name)) {
        photos.set(name, content);
      } else {
        throw new Error('فایل غیرمجاز در بسته پشتیبان وجود دارد.');
      }
    }

    if (!manifestBytes) throw new Error('فایل manifest.json در پشتیبان یافت نشد.');
    if (!dataJsonBytes) throw new Error('فایل data.json در پشتیبان یافت نشد.');

    const manifest = JSON.parse(new TextDecoder('utf-8').decode(manifestBytes)) as Record<
      string,
      unknown
    >;
    if (manifest.format !== BACKUP_FORMAT) throw new Error('فرمت فایل پشتیبان معتبر نیست.');
    if (manifest.version !== ZIP_BACKUP_VERSION) {
      throw new Error('نسخه فایل پشتیبان ZIP پشتیبانی نمی‌شود.');
    }

    const expectedHash =
      typeof manifest.sha256 === 'string' ? manifest.sha256.trim().toLowerCase() : '';
    const actualHash = await sha256Hex(dataJsonBytes);
    if (!expectedHash || expectedHash !== actualHash) {
      throw new Error(
        'بررسی سلامت فایل (SHA-256) ناموفق بود؛ فایل پشتیبان دستکاری یا خراب شده است.'
      );
    }

    const dataText = new TextDecoder('utf-8').decode(dataJsonBytes);
    return BackupService.parseAndValidate(dataText, photos);
  },
};
