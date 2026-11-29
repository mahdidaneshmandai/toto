import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import {
  AppSettings,
  Bird,
  BreedingEvent,
  CARE_TYPE_META,
  CareLog,
  CareType,
  CompletionStatus,
  DarkModePref,
  DatabaseSnapshot,
  MagazineUiState,
  Medication,
  OccurrenceState,
  PremiumLimits,
  REMINDER_KIND_META,
  Reminder,
  ReminderKind,
  RepeatType,
  TodayOccurrence,
  TrainingSession,
  VetOrder,
  VetOrderCategory,
  VetVisit,
  VocabularyItem,
  WeightEntry,
} from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { InputSanitizer } from '../utils/sanitizer';
import { generateId } from '../utils/imageUtils';
import { PremiumService } from '../services/premiumService';
import { createDemoSnapshot } from '../services/seedService';
import { BackupService } from '../services/backupService';
import { MagazineService } from '../services/magazineService';
import { ReminderService } from '../services/reminderService';

const DB_STORAGE_KEY = 'parrotyar_db_v1';
const SETTINGS_STORAGE_KEY = 'parrotyar_settings_v1';

const EMPTY_SNAPSHOT: DatabaseSnapshot = {
  birds: [],
  weights: [],
  careLogs: [],
  reminders: [],
  completions: [],
  vetVisits: [],
  medications: [],
  training: [],
  vocabulary: [],
  breeding: [],
  vetOrders: [],
};

const DEFAULT_SETTINGS: AppSettings = {
  darkMode: DarkModePref.SYSTEM,
  notificationsEnabled: true,
  onboardingDone: false,
  selectedBirdId: null,
  demoDataLoaded: false,
  isPremium: false,
};

function loadSnapshotFromStorage(): DatabaseSnapshot {
  try {
    const raw = localStorage.getItem(DB_STORAGE_KEY);
    if (!raw) return EMPTY_SNAPSHOT;
    const parsed = JSON.parse(raw) as Partial<DatabaseSnapshot>;
    return {
      birds: Array.isArray(parsed.birds) ? parsed.birds : [],
      weights: Array.isArray(parsed.weights) ? parsed.weights : [],
      careLogs: Array.isArray(parsed.careLogs) ? parsed.careLogs : [],
      reminders: Array.isArray(parsed.reminders) ? parsed.reminders : [],
      completions: Array.isArray(parsed.completions) ? parsed.completions : [],
      vetVisits: Array.isArray(parsed.vetVisits) ? parsed.vetVisits : [],
      medications: Array.isArray(parsed.medications) ? parsed.medications : [],
      training: Array.isArray(parsed.training) ? parsed.training : [],
      vocabulary: Array.isArray(parsed.vocabulary) ? parsed.vocabulary : [],
      breeding: Array.isArray(parsed.breeding) ? parsed.breeding : [],
      vetOrders: Array.isArray(parsed.vetOrders) ? parsed.vetOrders : [],
    };
  } catch {
    return EMPTY_SNAPSHOT;
  }
}

function loadSettingsFromStorage(): AppSettings {
  try {
    const raw = localStorage.getItem(SETTINGS_STORAGE_KEY);
    if (!raw) return DEFAULT_SETTINGS;
    const parsed = JSON.parse(raw) as Partial<AppSettings>;
    return {
      darkMode:
        parsed.darkMode && Object.values(DarkModePref).includes(parsed.darkMode)
          ? parsed.darkMode
          : DarkModePref.SYSTEM,
      notificationsEnabled:
        typeof parsed.notificationsEnabled === 'boolean' ? parsed.notificationsEnabled : true,
      onboardingDone: typeof parsed.onboardingDone === 'boolean' ? parsed.onboardingDone : false,
      selectedBirdId: typeof parsed.selectedBirdId === 'string' ? parsed.selectedBirdId : null,
      demoDataLoaded: typeof parsed.demoDataLoaded === 'boolean' ? parsed.demoDataLoaded : false,
      isPremium: typeof parsed.isPremium === 'boolean' ? parsed.isPremium : false,
    };
  } catch {
    return DEFAULT_SETTINGS;
  }
}

function upsertById<T extends { id: string }>(list: T[], item: T): T[] {
  const idx = list.findIndex((x) => x.id === item.id);
  if (idx === -1) return [...list, item];
  const next = [...list];
  next[idx] = item;
  return next;
}

export interface ToastItem {
  id: number;
  message: string;
}

export interface ParrotContextValue {
  db: DatabaseSnapshot;
  settings: AppSettings;
  limits: PremiumLimits;
  selectedBird: Bird | null;
  todayOccurrences: TodayOccurrence[];
  careStreak: number;
  magazineState: MagazineUiState;
  toast: ToastItem | null;
  showToast: (message: string) => void;
  dismissToast: () => void;

  // Bird actions
  selectBird: (birdId: string) => void;
  saveBird: (bird: Omit<Bird, 'id' | 'createdAt'> & { id?: string; createdAt?: number }) => string;
  deleteBird: (birdId: string) => void;
  loadDemoData: (finishOnboarding: boolean) => string;
  clearDemoData: () => void;

  // Weight actions
  saveWeight: (
    entry: Omit<WeightEntry, 'id' | 'createdAt'> & { id?: string; createdAt?: number },
    replaceExistingSameDayId?: string | null
  ) => string;
  deleteWeight: (id: string) => void;

  // Care actions
  toggleCareLog: (birdId: string, dateISO: string, type: CareType) => string;
  saveCareLogWithDetails: (
    birdId: string,
    dateISO: string,
    type: CareType,
    note: string | null,
    photo: string | null
  ) => void;
  deleteCareLog: (id: string) => void;
  computeCareStreak: (birdId: string) => number;

  // Reminder actions
  saveReminder: (
    reminder: Omit<Reminder, 'id' | 'createdAt'> & { id?: string; createdAt?: number }
  ) => Reminder;
  toggleReminderActive: (reminder: Reminder) => void;
  deleteReminder: (id: string) => void;
  markOccurrenceDone: (occ: TodayOccurrence) => void;
  snoozeOccurrence: (occ: TodayOccurrence, minutes: number) => void;

  // Health, Vet, Training, Breeding
  saveVetVisit: (
    visit: Omit<VetVisit, 'id' | 'createdAt'> & { id?: string; createdAt?: number },
    autoCreateFollowUpReminder: boolean,
    createOrderLinesFromVetOrders: boolean
  ) => void;
  deleteVetVisit: (id: string) => void;
  saveVetOrder: (
    order: Omit<VetOrder, 'id' | 'createdAt'> & { id?: string; createdAt?: number }
  ) => void;
  toggleVetOrderCompleted: (order: VetOrder) => void;
  deleteVetOrder: (id: string) => void;
  saveMedication: (
    med: Omit<Medication, 'id' | 'createdAt'> & { id?: string; createdAt?: number }
  ) => void;
  deleteMedication: (id: string) => void;
  saveTrainingSession: (
    session: Omit<TrainingSession, 'id' | 'createdAt'> & { id?: string; createdAt?: number }
  ) => void;
  deleteTrainingSession: (id: string) => void;
  saveVocabulary: (
    item: Omit<VocabularyItem, 'id' | 'createdAt'> & { id?: string; createdAt?: number }
  ) => void;
  deleteVocabulary: (id: string) => void;
  saveBreedingEvent: (
    event: Omit<BreedingEvent, 'id' | 'createdAt'> & { id?: string; createdAt?: number }
  ) => void;
  deleteBreedingEvent: (id: string) => void;

  // Settings & Backup
  completeOnboarding: () => void;
  setDarkMode: (pref: DarkModePref) => void;
  setNotificationsEnabled: (enabled: boolean) => Promise<void>;
  toggleDevPremium: () => void;
  exportBackupZipBytes: () => Promise<Uint8Array>;
  restoreBackupBytes: (bytes: Uint8Array) => Promise<DatabaseSnapshot>;

  // Magazine
  loadDailyMagazine: (forceRefresh?: boolean) => Promise<void>;
}

const ParrotContext = createContext<ParrotContextValue | null>(null);

export const ParrotProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [db, setDb] = useState<DatabaseSnapshot>(() => loadSnapshotFromStorage());
  const [settings, setSettings] = useState<AppSettings>(() => loadSettingsFromStorage());
  const [magazineState, setMagazineState] = useState<MagazineUiState>(
    () => MagazineService.getCachedState() ?? { status: 'idle' }
  );
  const [toast, setToast] = useState<ToastItem | null>(null);
  const toastTimerRef = useRef<number | null>(null);

  // Persist DB
  useEffect(() => {
    try {
      localStorage.setItem(DB_STORAGE_KEY, JSON.stringify(db));
    } catch {
      // Ignore storage quota errors
    }
  }, [db]);

  // Persist Settings
  useEffect(() => {
    try {
      localStorage.setItem(SETTINGS_STORAGE_KEY, JSON.stringify(settings));
    } catch {
      // Ignore storage quota errors
    }
  }, [settings]);

  // Sync dark mode class on <html>
  useEffect(() => {
    const applyTheme = () => {
      const prefersDark =
        typeof window !== 'undefined' &&
        typeof window.matchMedia === 'function' &&
        window.matchMedia('(prefers-color-scheme: dark)').matches;
      const shouldBeDark =
        settings.darkMode === DarkModePref.DARK ||
        (settings.darkMode === DarkModePref.SYSTEM && prefersDark);
      document.documentElement.classList.toggle('dark', shouldBeDark);
    };
    applyTheme();
    if (settings.darkMode === DarkModePref.SYSTEM && typeof window.matchMedia === 'function') {
      const mql = window.matchMedia('(prefers-color-scheme: dark)');
      mql.addEventListener('change', applyTheme);
      return () => mql.removeEventListener('change', applyTheme);
    }
    return undefined;
  }, [settings.darkMode]);

  const showToast = useCallback((message: string) => {
    if (toastTimerRef.current !== null) {
      window.clearTimeout(toastTimerRef.current);
    }
    setToast({ id: Date.now(), message });
    toastTimerRef.current = window.setTimeout(() => {
      setToast(null);
      toastTimerRef.current = null;
    }, 3400);
  }, []);

  const dismissToast = useCallback(() => {
    if (toastTimerRef.current !== null) {
      window.clearTimeout(toastTimerRef.current);
      toastTimerRef.current = null;
    }
    setToast(null);
  }, []);

  const limits = useMemo(() => PremiumService.limitsFor(settings.isPremium), [settings.isPremium]);

  const selectedBird = useMemo(() => {
    if (db.birds.length === 0) return null;
    return db.birds.find((b) => b.id === settings.selectedBirdId) ?? db.birds[0];
  }, [db.birds, settings.selectedBirdId]);

  const todayISO = JalaliUtils.todayISO();

  const todayOccurrences = useMemo(() => {
    return ReminderService.getOccurrencesForDate(
      todayISO,
      db.reminders,
      db.completions,
      db.medications
    );
  }, [todayISO, db.reminders, db.completions, db.medications]);

  const computeCareStreak = useCallback(
    (birdId: string): number => {
      const loggedDates = new Set(
        db.careLogs
          .filter((c) => c.birdId === birdId && (c.type === CareType.FED || c.type === CareType.WATER))
          .map((c) => c.date)
      );
      if (loggedDates.size === 0) return 0;
      let streak = 0;
      let checkDate = JalaliUtils.todayISO();
      if (!loggedDates.has(checkDate)) {
        const yesterday = JalaliUtils.addDaysISO(checkDate, -1);
        if (loggedDates.has(yesterday)) {
          checkDate = yesterday;
        } else {
          return 0;
        }
      }
      while (loggedDates.has(checkDate)) {
        streak++;
        checkDate = JalaliUtils.addDaysISO(checkDate, -1);
      }
      return streak;
    },
    [db.careLogs]
  );

  const careStreak = useMemo(() => {
    if (!selectedBird) return 0;
    return computeCareStreak(selectedBird.id);
  }, [selectedBird, computeCareStreak]);

  // Bird Actions
  const selectBird = useCallback((birdId: string) => {
    setSettings((prev) => ({ ...prev, selectedBirdId: birdId }));
  }, []);

  const saveBird = useCallback(
    (bird: Omit<Bird, 'id' | 'createdAt'> & { id?: string; createdAt?: number }) => {
      const finalBird: Bird = {
        ...bird,
        id: bird.id && bird.id.trim() ? bird.id : generateId(),
        createdAt: bird.createdAt ?? Date.now(),
      };
      setDb((prev) => ({
        ...prev,
        birds: upsertById(prev.birds, finalBird),
      }));
      setSettings((prev) => ({
        ...prev,
        selectedBirdId: finalBird.id,
        onboardingDone: true,
      }));
      return finalBird.id;
    },
    []
  );

  const deleteBird = useCallback((birdId: string) => {
    setDb((prev) => {
      const remainingBirds = prev.birds.filter((b) => b.id !== birdId);
      const removedReminderIds = new Set(
        prev.reminders.filter((r) => r.birdId === birdId).map((r) => r.id)
      );
      setSettings((s) => ({
        ...s,
        selectedBirdId:
          s.selectedBirdId === birdId ? (remainingBirds[0]?.id ?? null) : s.selectedBirdId,
      }));
      return {
        birds: remainingBirds,
        weights: prev.weights.filter((w) => w.birdId !== birdId),
        careLogs: prev.careLogs.filter((c) => c.birdId !== birdId),
        reminders: prev.reminders.filter((r) => r.birdId !== birdId),
        completions: prev.completions.filter((c) => !removedReminderIds.has(c.reminderId)),
        vetVisits: prev.vetVisits.filter((v) => v.birdId !== birdId),
        medications: prev.medications.filter((m) => m.birdId !== birdId),
        training: prev.training.filter((t) => t.birdId !== birdId),
        vocabulary: prev.vocabulary.filter((v) => v.birdId !== birdId),
        breeding: prev.breeding.filter((b) => b.birdId !== birdId),
        vetOrders: prev.vetOrders.filter((o) => o.birdId !== birdId),
      };
    });
  }, []);

  const loadDemoData = useCallback((finishOnboarding: boolean) => {
    const { snapshot, selectedBirdId } = createDemoSnapshot();
    const mergeById = <T extends { id: string }>(existing: T[], incoming: T[]) => {
      const map = new Map<string, T>();
      for (const e of existing) map.set(e.id, e);
      for (const i of incoming) map.set(i.id, i);
      return Array.from(map.values());
    };
    setDb((prev) => ({
      birds: mergeById(prev.birds, snapshot.birds),
      weights: mergeById(prev.weights, snapshot.weights),
      careLogs: mergeById(prev.careLogs, snapshot.careLogs),
      reminders: mergeById(prev.reminders, snapshot.reminders),
      completions: mergeById(prev.completions, snapshot.completions),
      vetVisits: mergeById(prev.vetVisits, snapshot.vetVisits),
      medications: mergeById(prev.medications, snapshot.medications),
      training: mergeById(prev.training, snapshot.training),
      vocabulary: mergeById(prev.vocabulary, snapshot.vocabulary),
      breeding: mergeById(prev.breeding, snapshot.breeding),
      vetOrders: mergeById(prev.vetOrders, snapshot.vetOrders),
    }));
    setSettings((prev) => ({
      ...prev,
      demoDataLoaded: true,
      selectedBirdId,
      onboardingDone: finishOnboarding ? true : prev.onboardingDone,
    }));
    return selectedBirdId;
  }, []);

  const clearDemoData = useCallback(() => {
    const notDemo = (id: string) => !id.startsWith('demo_');
    setDb((prev) => {
      const remainingBirds = prev.birds.filter((b) => notDemo(b.id));
      setSettings((s) => ({
        ...s,
        demoDataLoaded: false,
        selectedBirdId:
          s.selectedBirdId && s.selectedBirdId.startsWith('demo_')
            ? (remainingBirds[0]?.id ?? null)
            : s.selectedBirdId,
      }));
      return {
        birds: remainingBirds,
        weights: prev.weights.filter((w) => notDemo(w.id) && notDemo(w.birdId)),
        careLogs: prev.careLogs.filter((c) => notDemo(c.id) && notDemo(c.birdId)),
        reminders: prev.reminders.filter((r) => notDemo(r.id) && (!r.birdId || notDemo(r.birdId))),
        completions: prev.completions.filter((c) => notDemo(c.reminderId)),
        vetVisits: prev.vetVisits.filter((v) => notDemo(v.id) && notDemo(v.birdId)),
        medications: prev.medications.filter((m) => notDemo(m.id) && notDemo(m.birdId)),
        training: prev.training.filter((t) => notDemo(t.id) && notDemo(t.birdId)),
        vocabulary: prev.vocabulary.filter((v) => notDemo(v.id) && notDemo(v.birdId)),
        breeding: prev.breeding.filter((b) => notDemo(b.id) && notDemo(b.birdId)),
        vetOrders: prev.vetOrders.filter((o) => notDemo(o.id) && notDemo(o.birdId)),
      };
    });
  }, []);

  // Weight Actions
  const saveWeight = useCallback(
    (
      entry: Omit<WeightEntry, 'id' | 'createdAt'> & { id?: string; createdAt?: number },
      replaceExistingSameDayId?: string | null
    ) => {
      const id =
        replaceExistingSameDayId ?? (entry.id && entry.id.trim() ? entry.id : generateId());
      const finalEntry: WeightEntry = {
        ...entry,
        id,
        createdAt: entry.createdAt ?? Date.now(),
      };
      setDb((prev) => ({
        ...prev,
        weights: upsertById(prev.weights, finalEntry),
      }));
      return id;
    },
    []
  );

  const deleteWeight = useCallback((id: string) => {
    setDb((prev) => ({ ...prev, weights: prev.weights.filter((w) => w.id !== id) }));
  }, []);

  // Care Actions
  const toggleCareLog = useCallback((birdId: string, dateISO: string, type: CareType): string => {
    let feedbackMsg = '';
    setDb((prev) => {
      const existing = prev.careLogs.find(
        (c) => c.birdId === birdId && c.date === dateISO && c.type === type
      );
      if (existing) {
        feedbackMsg = `مورد «${CARE_TYPE_META[type].labelFa}» حذف شد.`;
        return {
          ...prev,
          careLogs: prev.careLogs.filter((c) => c.id !== existing.id),
        };
      }
      const meta = CARE_TYPE_META[type];
      feedbackMsg = meta.isWarning
        ? `علامت هشدار «${meta.labelFa}» ثبت شد؛ لطفاً وضعیت پرنده را با دامپزشک بررسی کنید.`
        : `«${meta.labelFa}» ثبت شد.`;
      const newLog: CareLog = {
        id: generateId(),
        birdId,
        date: dateISO,
        type,
        note: null,
        photo: null,
        createdAt: Date.now(),
      };
      return {
        ...prev,
        careLogs: [...prev.careLogs, newLog],
      };
    });
    return feedbackMsg;
  }, []);

  const saveCareLogWithDetails = useCallback(
    (
      birdId: string,
      dateISO: string,
      type: CareType,
      note: string | null,
      photo: string | null
    ) => {
      setDb((prev) => {
        const existing = prev.careLogs.find(
          (c) => c.birdId === birdId && c.date === dateISO && c.type === type
        );
        const item: CareLog = {
          id: existing?.id ?? generateId(),
          birdId,
          date: dateISO,
          type,
          note: note && note.trim() ? note.trim() : null,
          photo,
          createdAt: existing?.createdAt ?? Date.now(),
        };
        return {
          ...prev,
          careLogs: upsertById(prev.careLogs, item),
        };
      });
    },
    []
  );

  const deleteCareLog = useCallback((id: string) => {
    setDb((prev) => ({ ...prev, careLogs: prev.careLogs.filter((c) => c.id !== id) }));
  }, []);

  // Reminder Actions
  const saveReminder = useCallback(
    (reminder: Omit<Reminder, 'id' | 'createdAt'> & { id?: string; createdAt?: number }) => {
      const finalReminder: Reminder = {
        ...reminder,
        id: reminder.id && reminder.id.trim() ? reminder.id : generateId(),
        createdAt: reminder.createdAt ?? Date.now(),
      };
      setDb((prev) => ({ ...prev, reminders: upsertById(prev.reminders, finalReminder) }));
      return finalReminder;
    },
    []
  );

  const toggleReminderActive = useCallback((reminder: Reminder) => {
    const updated: Reminder = { ...reminder, active: !reminder.active };
    setDb((prev) => ({ ...prev, reminders: upsertById(prev.reminders, updated) }));
  }, []);

  const deleteReminder = useCallback((id: string) => {
    setDb((prev) => ({
      ...prev,
      reminders: prev.reminders.filter((r) => r.id !== id),
      completions: prev.completions.filter((c) => c.reminderId !== id),
    }));
  }, []);

  const markOccurrenceDone = useCallback(
    (occ: TodayOccurrence) => {
      if (occ.state === OccurrenceState.DONE) {
        setDb((prev) => ({
          ...prev,
          completions: prev.completions.filter(
            (c) => !(c.reminderId === occ.reminderId && c.occurrenceDate === occ.occurrenceDate)
          ),
        }));
        showToast('وضعیت انجام یادآور لغو شد.');
        return;
      }

      setDb((prev) => {
        const completionId = `${occ.reminderId}_${occ.occurrenceDate}`;
        const completion = {
          id: completionId,
          reminderId: occ.reminderId,
          occurrenceDate: occ.occurrenceDate,
          status: CompletionStatus.DONE,
          snoozeUntil: null,
          createdAt: Date.now(),
        };

        const linkedCare = REMINDER_KIND_META[occ.kind].linkedCareType;
        let nextCareLogs = prev.careLogs;
        if (linkedCare) {
          const targetBirdIds = occ.birdId ? [occ.birdId] : prev.birds.map((b) => b.id);
          const additions: CareLog[] = [];
          for (const bId of targetBirdIds) {
            const exists = prev.careLogs.some(
              (c) => c.birdId === bId && c.date === occ.occurrenceDate && c.type === linkedCare
            );
            if (!exists) {
              additions.push({
                id: generateId(),
                birdId: bId,
                date: occ.occurrenceDate,
                type: linkedCare,
                note: `ثبت خودکار از یادآور: ${occ.title}`,
                photo: null,
                createdAt: Date.now(),
              });
            }
          }
          if (additions.length > 0) {
            nextCareLogs = [...prev.careLogs, ...additions];
          }
        }

        return {
          ...prev,
          completions: upsertById(prev.completions, completion),
          careLogs: nextCareLogs,
        };
      });
      showToast('انجام شد و در پرونده ثبت گردید.');
    },
    [showToast]
  );

  const snoozeOccurrence = useCallback(
    (occ: TodayOccurrence, minutes: number) => {
      const until = Date.now() + minutes * 60_000;
      const compId = `${occ.reminderId}_${occ.occurrenceDate}`;
      setDb((prev) => ({
        ...prev,
        completions: upsertById(prev.completions, {
          id: compId,
          reminderId: occ.reminderId,
          occurrenceDate: occ.occurrenceDate,
          status: CompletionStatus.SNOOZED,
          snoozeUntil: until,
          createdAt: Date.now(),
        }),
      }));
      showToast('یادآور به تعویق افتاد.');
    },
    [showToast]
  );

  // Vet, Medications, Training, Breeding
  const saveVetVisit = useCallback(
    (
      visit: Omit<VetVisit, 'id' | 'createdAt'> & { id?: string; createdAt?: number },
      autoCreateFollowUpReminder: boolean,
      createOrderLinesFromVetOrders: boolean
    ) => {
      const finalVisit: VetVisit = {
        ...visit,
        id: visit.id && visit.id.trim() ? visit.id : generateId(),
        createdAt: visit.createdAt ?? Date.now(),
      };

      setDb((prev) => {
        let nextReminders = prev.reminders;
        if (
          autoCreateFollowUpReminder &&
          finalVisit.nextVisitDate &&
          InputSanitizer.isValidIsoDate(finalVisit.nextVisitDate)
        ) {
          const followUp: Reminder = {
            id: `vet_followup_${finalVisit.id}`,
            birdId: finalVisit.birdId,
            kind: ReminderKind.VET,
            title: `مراجعه بعدی دامپزشک (${finalVisit.clinic || finalVisit.reason})`,
            time: '10:00',
            startDate: finalVisit.nextVisitDate,
            repeat: RepeatType.NONE,
            weekdays: [],
            active: true,
            createdAt: Date.now(),
          };
          nextReminders = upsertById(prev.reminders, followUp);
        }

        let nextOrders = prev.vetOrders;
        if (createOrderLinesFromVetOrders && finalVisit.vetOrders && finalVisit.vetOrders.trim()) {
          const existingInstructions = new Set(
            prev.vetOrders
              .filter((o) => o.visitId === finalVisit.id)
              .map((o) => o.instruction)
          );
          const rawLines = finalVisit.vetOrders
            .split(/[\n؛]/)
            .map((line) => line.trim().replace(/^[-•*]+\s*/, '').trim())
            .filter((line) => line.length >= 3 && !existingInstructions.has(line));
          const uniqueLines = Array.from(new Set(rawLines));
          const createdOrders: VetOrder[] = uniqueLines.map((line) => ({
            id: generateId(),
            birdId: finalVisit.birdId,
            visitId: finalVisit.id,
            instruction: line,
            category: VetOrderCategory.GENERAL,
            dueDate: finalVisit.nextVisitDate ?? null,
            completed: false,
            createdAt: Date.now(),
          }));
          if (createdOrders.length > 0) {
            nextOrders = [...prev.vetOrders, ...createdOrders];
          }
        }

        return {
          ...prev,
          vetVisits: upsertById(prev.vetVisits, finalVisit),
          reminders: nextReminders,
          vetOrders: nextOrders,
        };
      });
    },
    []
  );

  const deleteVetVisit = useCallback((id: string) => {
    setDb((prev) => ({ ...prev, vetVisits: prev.vetVisits.filter((v) => v.id !== id) }));
  }, []);

  const saveVetOrder = useCallback(
    (order: Omit<VetOrder, 'id' | 'createdAt'> & { id?: string; createdAt?: number }) => {
      const finalOrder: VetOrder = {
        ...order,
        id: order.id && order.id.trim() ? order.id : generateId(),
        createdAt: order.createdAt ?? Date.now(),
      };
      setDb((prev) => ({ ...prev, vetOrders: upsertById(prev.vetOrders, finalOrder) }));
    },
    []
  );

  const toggleVetOrderCompleted = useCallback(
    (order: VetOrder) => {
      const updated: VetOrder = { ...order, completed: !order.completed };
      setDb((prev) => ({ ...prev, vetOrders: upsertById(prev.vetOrders, updated) }));
      showToast(updated.completed ? 'دستور پزشک انجام شد.' : 'دستور به حالت در جریان برگشت.');
    },
    [showToast]
  );

  const deleteVetOrder = useCallback((id: string) => {
    setDb((prev) => ({ ...prev, vetOrders: prev.vetOrders.filter((o) => o.id !== id) }));
  }, []);

  const saveMedication = useCallback(
    (med: Omit<Medication, 'id' | 'createdAt'> & { id?: string; createdAt?: number }) => {
      const finalMed: Medication = {
        ...med,
        id: med.id && med.id.trim() ? med.id : generateId(),
        createdAt: med.createdAt ?? Date.now(),
      };
      setDb((prev) => ({ ...prev, medications: upsertById(prev.medications, finalMed) }));
    },
    []
  );

  const deleteMedication = useCallback((id: string) => {
    setDb((prev) => ({ ...prev, medications: prev.medications.filter((m) => m.id !== id) }));
  }, []);

  const saveTrainingSession = useCallback(
    (
      session: Omit<TrainingSession, 'id' | 'createdAt'> & { id?: string; createdAt?: number }
    ) => {
      const finalSession: TrainingSession = {
        ...session,
        id: session.id && session.id.trim() ? session.id : generateId(),
        createdAt: session.createdAt ?? Date.now(),
      };
      setDb((prev) => ({ ...prev, training: upsertById(prev.training, finalSession) }));
    },
    []
  );

  const deleteTrainingSession = useCallback((id: string) => {
    setDb((prev) => ({ ...prev, training: prev.training.filter((t) => t.id !== id) }));
  }, []);

  const saveVocabulary = useCallback(
    (item: Omit<VocabularyItem, 'id' | 'createdAt'> & { id?: string; createdAt?: number }) => {
      const finalItem: VocabularyItem = {
        ...item,
        id: item.id && item.id.trim() ? item.id : generateId(),
        createdAt: item.createdAt ?? Date.now(),
      };
      setDb((prev) => ({ ...prev, vocabulary: upsertById(prev.vocabulary, finalItem) }));
    },
    []
  );

  const deleteVocabulary = useCallback((id: string) => {
    setDb((prev) => ({ ...prev, vocabulary: prev.vocabulary.filter((v) => v.id !== id) }));
  }, []);

  const saveBreedingEvent = useCallback(
    (event: Omit<BreedingEvent, 'id' | 'createdAt'> & { id?: string; createdAt?: number }) => {
      const finalEvent: BreedingEvent = {
        ...event,
        id: event.id && event.id.trim() ? event.id : generateId(),
        createdAt: event.createdAt ?? Date.now(),
      };
      setDb((prev) => ({ ...prev, breeding: upsertById(prev.breeding, finalEvent) }));
    },
    []
  );

  const deleteBreedingEvent = useCallback((id: string) => {
    setDb((prev) => ({ ...prev, breeding: prev.breeding.filter((b) => b.id !== id) }));
  }, []);

  // Settings & Backup
  const completeOnboarding = useCallback(() => {
    setSettings((prev) => ({ ...prev, onboardingDone: true }));
  }, []);

  const setDarkMode = useCallback((darkMode: DarkModePref) => {
    setSettings((prev) => ({ ...prev, darkMode }));
  }, []);

  const setNotificationsEnabled = useCallback(async (enabled: boolean) => {
    if (enabled && typeof Notification !== 'undefined' && Notification.permission === 'default') {
      try {
        await Notification.requestPermission();
      } catch {
        // Ignore browser permission error
      }
    }
    setSettings((prev) => ({ ...prev, notificationsEnabled: enabled }));
  }, []);

  const toggleDevPremium = useCallback(() => {
    setSettings((prev) => {
      const next = !prev.isPremium;
      showToast(next ? 'حالت آزمایشی نسخه کامل فعال شد.' : 'نسخه رایگان فعال شد.');
      return { ...prev, isPremium: next };
    });
  }, [showToast]);

  const exportBackupZipBytes = useCallback(async () => {
    return BackupService.exportZipBytes(db);
  }, [db]);

  const restoreBackupBytes = useCallback(async (bytes: Uint8Array) => {
    const restored = await BackupService.parseBackupBytes(bytes);
    setDb(restored);
    setSettings((prev) => ({
      ...prev,
      selectedBirdId: restored.birds[0]?.id ?? null,
      onboardingDone: true,
    }));
    return restored;
  }, []);

  // Magazine
  const loadDailyMagazine = useCallback(async (forceRefresh = false) => {
    setMagazineState({ status: 'loading' });
    const next = await MagazineService.fetchDailyMagazine(forceRefresh);
    setMagazineState(next);
  }, []);

  const value: ParrotContextValue = {
    db,
    settings,
    limits,
    selectedBird,
    todayOccurrences,
    careStreak,
    magazineState,
    toast,
    showToast,
    dismissToast,
    selectBird,
    saveBird,
    deleteBird,
    loadDemoData,
    clearDemoData,
    saveWeight,
    deleteWeight,
    toggleCareLog,
    saveCareLogWithDetails,
    deleteCareLog,
    computeCareStreak,
    saveReminder,
    toggleReminderActive,
    deleteReminder,
    markOccurrenceDone,
    snoozeOccurrence,
    saveVetVisit,
    deleteVetVisit,
    saveVetOrder,
    toggleVetOrderCompleted,
    deleteVetOrder,
    saveMedication,
    deleteMedication,
    saveTrainingSession,
    deleteTrainingSession,
    saveVocabulary,
    deleteVocabulary,
    saveBreedingEvent,
    deleteBreedingEvent,
    completeOnboarding,
    setDarkMode,
    setNotificationsEnabled,
    toggleDevPremium,
    exportBackupZipBytes,
    restoreBackupBytes,
    loadDailyMagazine,
  };

  return <ParrotContext.Provider value={value}>{children}</ParrotContext.Provider>;
};

export function useParrot(): ParrotContextValue {
  const ctx = useContext(ParrotContext);
  if (!ctx) throw new Error('useParrot must be used inside ParrotProvider');
  return ctx;
}
