import { PremiumLimits } from '../types/models';

export const PREMIUM_PRICE_TEXT = '۴۹٬۰۰۰ تومان (یک‌باره)';

export const PremiumService = {
  limitsFor(isPremium: boolean): PremiumLimits {
    if (isPremium) {
      return {
        maxBirds: 999,
        maxActiveReminders: 999,
        freeSpeciesLimit: 999,
        freeFoodsLimit: 999,
        weightVisibleDays: null,
        canExportPdf: true,
        canBackup: true,
        canBreeding: true,
      };
    }
    return {
      maxBirds: 1,
      maxActiveReminders: 3,
      freeSpeciesLimit: 5,
      freeFoodsLimit: 30,
      weightVisibleDays: 90,
      canExportPdf: false,
      canBackup: false,
      canBreeding: false,
    };
  },
};
