const PERSIAN_DIGITS = ['۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'];

export const PersianDigits = {
  toFa(input: string | number, decimals = 1): string {
    if (typeof input === 'number') {
      if (!Number.isFinite(input)) return '';
      if (Number.isInteger(input) && decimals <= 0) {
        return PersianDigits.toFa(String(Math.trunc(input)));
      }
      if (decimals <= 0) {
        return PersianDigits.toFa(String(Math.trunc(input)));
      }
      const fixed = input.toFixed(decimals).replace(/\.?0+$/, '');
      return PersianDigits.toFa(fixed.replace('.', '٫'));
    }
    if (!input) return input;
    let out = '';
    for (let i = 0; i < input.length; i++) {
      const ch = input[i];
      const code = ch.charCodeAt(0);
      if (code >= 48 && code <= 57) {
        out += PERSIAN_DIGITS[code - 48];
      } else if (code >= 0x0660 && code <= 0x0669) {
        out += PERSIAN_DIGITS[code - 0x0660];
      } else {
        out += ch;
      }
    }
    return out;
  },

  toFaInt(num: number): string {
    return PersianDigits.toFa(String(Math.trunc(num)));
  },

  formatFaNumber(num: number): string {
    const raw = Math.trunc(num).toLocaleString('en-US');
    return PersianDigits.toFa(raw.replace(/,/g, '٬'));
  },

  toEn(input: string): string {
    if (!input) return input;
    let out = '';
    for (let i = 0; i < input.length; i++) {
      const ch = input[i];
      const code = ch.charCodeAt(0);
      if (code >= 0x06f0 && code <= 0x06f9) {
        out += String.fromCharCode(48 + (code - 0x06f0));
      } else if (code >= 0x0660 && code <= 0x0669) {
        out += String.fromCharCode(48 + (code - 0x0660));
      } else if (ch === '٫' || ch === '،') {
        out += '.';
      } else {
        out += ch;
      }
    }
    return out;
  },
};
