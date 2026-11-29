import { findSpeciesById } from '../data/species';
import {
  Bird,
  CARE_TYPE_META,
  CareLog,
  CareType,
  GENDER_LABELS,
  MED_TIME_SLOT_META,
  Medication,
  VET_ORDER_CATEGORY_LABELS,
  VetOrder,
  VetVisit,
  WeightEntry,
} from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';
import { WeightService } from './weightService';

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function buildWeightSvg(entries: WeightEntry[], healthyRange?: [number, number]): string {
  if (entries.length < 2) {
    return `<p style="color:#6B7280">برای رسم نمودار حداقل دو ثبت وزن لازم است.</p>`;
  }

  const width = 560;
  const height = 170;
  const padL = 44;
  const padR = 16;
  const padT = 16;
  const padB = 26;
  const plotW = width - padL - padR;
  const plotH = height - padT - padB;

  const values = entries.map((e) => e.grams);
  const minCandidates = [...values];
  const maxCandidates = [...values];
  if (healthyRange) {
    minCandidates.push(healthyRange[0]);
    maxCandidates.push(healthyRange[1]);
  }
  const minData = Math.min(...minCandidates);
  const maxData = Math.max(...maxCandidates);
  const yMin = Math.max(0, minData - 5);
  const yMax = Math.max(yMin + 10, maxData + 5);

  const yFor = (v: number): number => {
    const ratio = (v - yMin) / (yMax - yMin);
    return padT + plotH - ratio * plotH;
  };

  const n = entries.length;
  const points = entries.map((e, idx) => {
    const x = padL + plotW - (idx / (n - 1)) * plotW;
    const y = yFor(e.grams);
    return { x, y };
  });

  const polyStr = points.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' ');

  let bandSvg = '';
  if (healthyRange) {
    const yTop = yFor(healthyRange[1]);
    const yBot = yFor(healthyRange[0]);
    const h = Math.max(2, yBot - yTop);
    bandSvg = `<rect x="${padL.toFixed(1)}" y="${yTop.toFixed(1)}" width="${plotW.toFixed(1)}" height="${h.toFixed(1)}" fill="#16A34A" fill-opacity="0.14" />`;
  }

  const dots = points
    .map(
      (p) =>
        `<circle cx="${p.x.toFixed(1)}" cy="${p.y.toFixed(1)}" r="3" fill="#0F9D8A" />`
    )
    .join('');

  return `
    <svg viewBox="0 0 560 170" width="100%" style="border:1px solid #E5E7EB;border-radius:8px;background:#fff;">
      ${bandSvg}
      <line x1="${padL}" y1="${padT}" x2="${padL}" y2="${padT + plotH}" stroke="#D1D5DB" />
      <line x1="${padL}" y1="${padT + plotH}" x2="${padL + plotW}" y2="${padT + plotH}" stroke="#D1D5DB" />
      <polyline fill="none" stroke="#0F9D8A" stroke-width="2.5" points="${polyStr}" />
      ${dots}
      <text x="8" y="${padT + 10}" font-size="10" fill="#6B7280">${PersianDigits.toFaInt(Math.round(yMax))}</text>
      <text x="8" y="${padT + plotH}" font-size="10" fill="#6B7280">${PersianDigits.toFaInt(Math.round(yMin))}</text>
      <text x="${padL + plotW - 55}" y="${height - 6}" font-size="9.5" fill="#6B7280">${escapeHtml(JalaliUtils.formatJalali(entries[0].date, 'short'))}</text>
      <text x="${padL}" y="${height - 6}" font-size="9.5" fill="#6B7280">${escapeHtml(JalaliUtils.formatJalali(entries[entries.length - 1].date, 'short'))}</text>
    </svg>
  `.trim();
}

export const ReportService = {
  buildReportHtml(
    bird: Bird,
    weights: WeightEntry[],
    careLogs: CareLog[],
    medications: Medication[],
    vetVisits: VetVisit[],
    vetOrders: VetOrder[] = []
  ): string {
    const species = findSpeciesById(bird.speciesId);
    const todayISO = JalaliUtils.todayISO();
    const cutoff90 = JalaliUtils.addDaysISO(todayISO, -90);
    const recentWeights = weights
      .filter((w) => w.date >= cutoff90)
      .sort((a, b) => a.date.localeCompare(b.date));
    const stats = WeightService.computeStats(weights);
    const speciesName = species?.nameFa ?? 'نامشخص';
    const healthyRange = species
      ? `${PersianDigits.toFaInt(species.weightRange[0])} تا ${PersianDigits.toFaInt(species.weightRange[1])} گرم`
      : 'نامشخص';

    const svgChart = buildWeightSvg(recentWeights, species?.weightRange);

    const careCutoff30 = JalaliUtils.addDaysISO(todayISO, -30);
    const recentCare = careLogs.filter((c) => c.date >= careCutoff30);
    const warningLogs30 = recentCare
      .filter((c) => CARE_TYPE_META[c.type].isWarning)
      .sort((a, b) => b.date.localeCompare(a.date));

    const careCounts = Object.values(CareType)
      .map((type) => ({ type, count: recentCare.filter((c) => c.type === type).length }))
      .filter((item) => item.count > 0);

    const parts: string[] = [];
    parts.push(`
      <!DOCTYPE html>
      <html lang="fa" dir="rtl">
      <head>
        <meta charset="utf-8" />
        <title>گزارش سلامت ${escapeHtml(bird.name)}</title>
        <style>
          @page { size: A4; margin: 14mm; }
          body {
            font-family: Vazirmatn, Tahoma, "Noto Naskh Arabic", sans-serif;
            direction: rtl;
            color: #111827;
            background: #ffffff;
            font-size: 12px;
            line-height: 1.65;
            margin: 0;
            padding: 12px;
          }
          .header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            border-bottom: 2px solid #0F9D8A;
            padding-bottom: 10px;
            margin-bottom: 14px;
          }
          .brand { font-size: 18px; font-weight: bold; color: #0B6E61; }
          .date { font-size: 11px; color: #4B5563; }
          .card {
            border: 1px solid #D1FAE5;
            background: #F7FAF9;
            border-radius: 10px;
            padding: 10px 14px;
            margin-bottom: 12px;
          }
          h2 {
            font-size: 14px;
            color: #0B6E61;
            margin: 14px 0 6px 0;
            border-right: 4px solid #0F9D8A;
            padding-right: 8px;
          }
          .grid {
            display: grid;
            grid-template-columns: repeat(2, 1fr);
            gap: 6px 14px;
          }
          table {
            width: 100%;
            border-collapse: collapse;
            margin-top: 6px;
            font-size: 11px;
          }
          th, td {
            border: 1px solid #E5E7EB;
            padding: 5px 8px;
            text-align: right;
          }
          th { background: #ECFDF5; color: #065F46; }
          .alert {
            background: #FEF2F2;
            border: 1px solid #FCA5A5;
            color: #991B1B;
            padding: 8px 12px;
            border-radius: 8px;
            margin-bottom: 10px;
            font-weight: bold;
          }
          .disclaimer {
            margin-top: 18px;
            padding-top: 8px;
            border-top: 1px dashed #9CA3AF;
            font-size: 10.5px;
            color: #4B5563;
          }
        </style>
      </head>
      <body>
        <div class="header">
          <div class="brand">طوطی‌یار — گزارش سلامت و مراقبت پرنده</div>
          <div class="date">تاریخ صدور: ${escapeHtml(JalaliUtils.formatJalali(todayISO, 'long'))}</div>
        </div>
        <div class="card">
          <div class="grid">
            <div><strong>نام پرنده:</strong> ${escapeHtml(bird.name)}</div>
            <div><strong>گونه:</strong> ${escapeHtml(speciesName)}</div>
            <div><strong>جنسیت:</strong> ${escapeHtml(GENDER_LABELS[bird.gender])}</div>
            <div><strong>سن تقریبی:</strong> ${escapeHtml(JalaliUtils.ageText(bird.birthday))}</div>
            <div><strong>بازه وزن سالم گونه:</strong> ${escapeHtml(healthyRange)}</div>
            <div><strong>آخرین وزن ثبت‌شده:</strong> ${stats.latestGrams !== null ? `${PersianDigits.toFa(stats.latestGrams, 1)} گرم` : 'ثبت نشده'}</div>
          </div>
          ${bird.notes && bird.notes.trim() ? `<div style="margin-top:6px"><strong>یادداشت:</strong> ${escapeHtml(bird.notes)}</div>` : ''}
        </div>
    `);

    if (stats.alert) {
      parts.push(`<div class="alert">هشدار پایش وزن: ${escapeHtml(stats.alert.messageFa)}</div>`);
    }

    parts.push(`<h2>نمودار و جدول وزن (۹۰ روز گذشته)</h2>`);
    parts.push(svgChart);

    if (recentWeights.length > 0) {
      parts.push(`<table><tr><th>تاریخ (شمسی)</th><th>وزن (گرم)</th><th>یادداشت</th></tr>`);
      for (const w of [...recentWeights].reverse().slice(0, 15)) {
        parts.push(
          `<tr><td>${escapeHtml(JalaliUtils.formatJalali(w.date, 'long'))}</td>` +
            `<td>${PersianDigits.toFa(w.grams, 1)}</td>` +
            `<td>${escapeHtml(w.note || '—')}</td></tr>`
        );
      }
      parts.push(`</table>`);
    } else {
      parts.push(`<p>وزنی در ۹۰ روز گذشته ثبت نشده است.</p>`);
    }

    if (warningLogs30.length > 0) {
      parts.push(`<h2>علائم هشدار مشاهده‌شده (۳۰ روز اخیر)</h2>`);
      parts.push(`<table><tr><th>تاریخ</th><th>علامت بالینی</th><th>یادداشت</th></tr>`);
      for (const w of warningLogs30) {
        parts.push(
          `<tr><td>${escapeHtml(JalaliUtils.formatJalali(w.date, 'long'))}</td>` +
            `<td>${escapeHtml(CARE_TYPE_META[w.type].labelFa)}</td>` +
            `<td>${escapeHtml(w.note || '—')}</td></tr>`
        );
      }
      parts.push(`</table>`);
    }

    parts.push(`<h2>خلاصه مراقبت‌های ۳۰ روز اخیر</h2>`);
    if (careCounts.length > 0) {
      parts.push(`<table><tr><th>نوع مراقبت</th><th>تعداد ثبت</th></tr>`);
      for (const { type, count } of careCounts) {
        parts.push(
          `<tr><td>${escapeHtml(CARE_TYPE_META[type].labelFa)}</td><td>${PersianDigits.toFaInt(count)} بار</td></tr>`
        );
      }
      parts.push(`</table>`);
    } else {
      parts.push(`<p>موردی در ۳۰ روز اخیر ثبت نشده است.</p>`);
    }

    parts.push(`<h2>داروها و مکمل‌ها</h2>`);
    if (medications.length > 0) {
      parts.push(`<table><tr><th>نام دارو</th><th>دوز</th><th>نوبت</th><th>شروع تا پایان</th><th>توضیح پزشک</th></tr>`);
      for (const m of medications) {
        const endText =
          !m.endDate || !m.endDate.trim() ? 'ادامه‌دار' : JalaliUtils.formatJalali(m.endDate, 'short');
        const slotsText = m.times.map((t) => MED_TIME_SLOT_META[t].labelFa).join('، ');
        parts.push(
          `<tr><td>${escapeHtml(m.name)}</td><td>${escapeHtml(m.dose || '—')}</td>` +
            `<td>${escapeHtml(slotsText)}</td><td>${escapeHtml(JalaliUtils.formatJalali(m.startDate, 'short'))} تا ${escapeHtml(endText)}</td>` +
            `<td>${escapeHtml(m.notes || '—')}</td></tr>`
        );
      }
      parts.push(`</table>`);
    } else {
      parts.push(`<p>دارویی ثبت نشده است.</p>`);
    }

    parts.push(`<h2>توصیه‌ها و دستورات دامپزشک</h2>`);
    if (vetOrders.length > 0) {
      parts.push(`<table><tr><th>دسته</th><th>دستور پزشک</th><th>مهلت / وضعیت</th></tr>`);
      const sortedOrders = [...vetOrders].sort((a, b) => Number(a.completed) - Number(b.completed));
      for (const vo of sortedOrders) {
        let statusStr = vo.completed ? 'انجام‌شده' : 'در جریان';
        if (vo.dueDate && vo.dueDate.trim()) {
          statusStr += ` · ${JalaliUtils.formatJalali(vo.dueDate, 'short')}`;
        }
        parts.push(
          `<tr><td>${escapeHtml(VET_ORDER_CATEGORY_LABELS[vo.category])}</td>` +
            `<td>${escapeHtml(vo.instruction)}</td>` +
            `<td>${escapeHtml(statusStr)}</td></tr>`
        );
      }
      parts.push(`</table>`);
    } else {
      parts.push(`<p>دستور جداگانه‌ای ثبت نشده است.</p>`);
    }

    parts.push(`<h2>تاریخچه ویزیت‌های دامپزشکی</h2>`);
    if (vetVisits.length > 0) {
      parts.push(`<table><tr><th>تاریخ</th><th>کلینیک / پزشک</th><th>وزن مطب</th><th>علت و آزمایش‌ها</th><th>تشخیص، درمان و نوبت بعد</th></tr>`);
      const sortedVisits = [...vetVisits].sort((a, b) => b.date.localeCompare(a.date));
      for (const v of sortedVisits) {
        const clinicCol = [v.clinic, v.vetName, v.clinicPhone]
          .filter((s): s is string => Boolean(s && s.trim()))
          .join(' · ');
        const weightCol =
          v.weightAtVisitGrams !== null && v.weightAtVisitGrams !== undefined
            ? `${PersianDigits.toFa(v.weightAtVisitGrams, 1)} گ`
            : '—';
        const reasonCol = [v.reason, v.testsPerformed ? `آزمایش: ${v.testsPerformed}` : null]
          .filter((s): s is string => Boolean(s && s.trim()))
          .join(' — ');
        const diagParts: string[] = [];
        if (v.diagnosis && v.diagnosis.trim()) diagParts.push(`تشخیص: ${v.diagnosis}`);
        if (v.treatment && v.treatment.trim()) diagParts.push(`درمان: ${v.treatment}`);
        if (v.vetOrders && v.vetOrders.trim()) diagParts.push(`توصیه: ${v.vetOrders}`);
        if (v.nextVisitDate && v.nextVisitDate.trim()) {
          diagParts.push(`مراجعه بعدی: ${JalaliUtils.formatJalali(v.nextVisitDate, 'long')}`);
        }
        const diagCol = diagParts.join(' | ');
        parts.push(
          `<tr><td>${escapeHtml(JalaliUtils.formatJalali(v.date, 'long'))}</td>` +
            `<td>${escapeHtml(clinicCol || '—')}</td>` +
            `<td>${escapeHtml(weightCol)}</td>` +
            `<td>${escapeHtml(reasonCol)}</td>` +
            `<td>${escapeHtml(diagCol || '—')}</td></tr>`
        );
      }
      parts.push(`</table>`);
    } else {
      parts.push(`<p>سابقه ویزیتی ثبت نشده است.</p>`);
    }

    parts.push(`
        <div class="disclaimer">
          تذکر مهم: این گزارش بر اساس داده‌های ثبت‌شده توسط صاحب پرنده تولید شده و جایگزین معاینه و تشخیص دامپزشک متخصص پرندگان نیست.
        </div>
      </body>
      </html>
    `);

    return parts.join('\n');
  },

  printReportHtml(html: string): boolean {
    try {
      const iframe = document.createElement('iframe');
      iframe.setAttribute('aria-hidden', 'true');
      iframe.className = 'fixed -left-[9999px] top-0 w-[210mm] h-[297mm] opacity-0 pointer-events-none border-0';
      document.body.appendChild(iframe);

      const doc = iframe.contentDocument;
      const win = iframe.contentWindow;
      if (!doc || !win) {
        iframe.remove();
        return false;
      }

      doc.open();
      doc.write(html);
      doc.close();

      const cleanup = () => {
        setTimeout(() => {
          iframe.remove();
        }, 1000);
      };

      win.addEventListener('afterprint', cleanup, { once: true });
      setTimeout(() => {
        try {
          win.focus();
          win.print();
        } finally {
          setTimeout(() => {
            if (iframe.parentNode) iframe.remove();
          }, 5000);
        }
      }, 150);

      return true;
    } catch {
      return false;
    }
  },

  downloadReportHtml(birdName: string, html: string): void {
    const blob = new Blob([html], { type: 'text/html;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `parrotyar-report-${birdName.replace(/\s+/g, '_')}.html`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  },
};
