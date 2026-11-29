import React from 'react';
import {
  ArrowRight,
  Bell,
  BookOpen,
  Home,
  LayoutGrid,
  RefreshCw,
} from 'lucide-react';
import { useParrot } from '../context/ParrotContext';
import { BirdSwitcherChip } from './CommonComponents';
import { ParrotFootIcon } from './Icons';

export type TopTab = 'home' | 'birds' | 'reminders' | 'guides' | 'more';

interface AppShellProps {
  title: string;
  activeTab: TopTab;
  isTopLevel: boolean;
  isMagazineScreen?: boolean;
  onBack: () => void;
  onNavigateTab: (tab: TopTab) => void;
  children: React.ReactNode;
}

const NAV_ITEMS: { key: TopTab; label: string; icon: (active: boolean) => React.ReactNode }[] = [
  { key: 'home', label: 'خانه', icon: () => <Home className="w-5 h-5" /> },
  { key: 'birds', label: 'پرنده‌ها', icon: () => <ParrotFootIcon className="w-5 h-5" /> },
  { key: 'reminders', label: 'یادآور', icon: () => <Bell className="w-5 h-5" /> },
  { key: 'guides', label: 'راهنما', icon: () => <BookOpen className="w-5 h-5" /> },
  { key: 'more', label: 'بیشتر', icon: () => <LayoutGrid className="w-5 h-5" /> },
];

export const AppShell: React.FC<AppShellProps> = ({
  title,
  activeTab,
  isTopLevel,
  isMagazineScreen = false,
  onBack,
  onNavigateTab,
  children,
}) => {
  const {
    db,
    selectedBird,
    selectBird,
    loadDailyMagazine,
    magazineState,
    toast,
    dismissToast,
  } = useParrot();

  return (
    <div className="min-h-screen bg-[var(--bg)] text-[var(--text-primary)] flex flex-col md:flex-row">
      {/* Desktop Sidebar */}
      <aside className="hidden md:flex md:w-64 md:flex-col md:fixed md:inset-y-0 md:right-0 bg-[var(--surface)] border-l border-[var(--outline)] z-30">
        <div className="p-5 border-b border-[var(--outline)]/70 flex items-center gap-3">
          <div className="w-10 h-10 rounded-2xl bg-[var(--primary-container)] text-[var(--on-primary-container)] flex items-center justify-center">
            <ParrotFootIcon className="w-6 h-6" />
          </div>
          <div>
            <div className="font-bold text-base text-[var(--text-primary)]">طوطی‌یار</div>
            <div className="text-[11px] text-[var(--text-secondary)]">همراه مراقبت و سلامت طوطی</div>
          </div>
        </div>

        <nav className="flex-1 p-3 space-y-1">
          {NAV_ITEMS.map((item) => {
            const active = activeTab === item.key;
            return (
              <button
                key={item.key}
                type="button"
                onClick={() => onNavigateTab(item.key)}
                className={`w-full flex items-center gap-3 px-4 py-3 rounded-2xl text-sm font-bold transition cursor-pointer ${
                  active
                    ? 'bg-[var(--primary-container)] text-[var(--on-primary-container)]'
                    : 'text-[var(--text-secondary)] hover:bg-[var(--surface-variant)]/60'
                }`}
              >
                {item.icon(active)}
                <span>{item.label}</span>
              </button>
            );
          })}
        </nav>

        {selectedBird && (
          <div className="p-4 border-t border-[var(--outline)]/70">
            <div className="text-[11px] text-[var(--text-secondary)] mb-2">پرنده فعال</div>
            <BirdSwitcherChip
              birds={db.birds}
              selectedBird={selectedBird}
              onSelect={selectBird}
            />
          </div>
        )}
      </aside>

      {/* Main Content Area */}
      <div className="flex-1 md:mr-64 flex flex-col min-h-screen">
        {/* Top Bar */}
        <header className="sticky top-0 z-20 bg-[var(--surface)]/95 backdrop-blur border-b border-[var(--outline)]/70 px-4 h-16 flex items-center justify-between gap-3">
          <div className="flex items-center gap-2 min-w-0">
            {!isTopLevel && (
              <button
                type="button"
                onClick={onBack}
                aria-label="بازگشت"
                className="p-2 rounded-xl hover:bg-[var(--surface-variant)] text-[var(--text-primary)] cursor-pointer"
              >
                <ArrowRight className="w-5 h-5" />
              </button>
            )}
            <h1 className="text-lg font-bold text-[var(--text-primary)] truncate">{title}</h1>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            {isMagazineScreen ? (
              <button
                type="button"
                onClick={() => loadDailyMagazine(true)}
                disabled={magazineState.status === 'loading'}
                aria-label="به‌روزرسانی مجله"
                className="p-2 rounded-xl bg-[var(--primary-container)] text-[var(--on-primary-container)] hover:opacity-90 disabled:opacity-50 cursor-pointer"
              >
                <RefreshCw
                  className={`w-5 h-5 ${magazineState.status === 'loading' ? 'animate-spin' : ''}`}
                />
              </button>
            ) : (
              <div className="md:hidden">
                <BirdSwitcherChip
                  birds={db.birds}
                  selectedBird={selectedBird}
                  onSelect={selectBird}
                />
              </div>
            )}
          </div>
        </header>

        {/* Page Body */}
        <main className="flex-1 w-full max-w-3xl mx-auto px-4 pt-4 pb-24 md:pb-8">
          {children}
        </main>
      </div>

      {/* Mobile Bottom Navigation */}
      <nav className="md:hidden fixed bottom-0 inset-x-0 z-30 bg-[var(--surface)] border-t border-[var(--outline)] px-2 py-1.5 flex items-center justify-around">
        {NAV_ITEMS.map((item) => {
          const active = activeTab === item.key;
          return (
            <button
              key={item.key}
              type="button"
              onClick={() => onNavigateTab(item.key)}
              className={`flex flex-col items-center justify-center gap-0.5 px-3 py-1.5 rounded-2xl text-[11px] font-bold transition cursor-pointer ${
                active
                  ? 'text-[var(--primary)] bg-[var(--primary-container)]/60'
                  : 'text-[var(--text-secondary)]'
              }`}
            >
              {item.icon(active)}
              <span>{item.label}</span>
            </button>
          );
        })}
      </nav>

      {/* Toast Snackbar */}
      {toast && (
        <div
          key={toast.id}
          onClick={dismissToast}
          className="fixed bottom-20 md:bottom-6 left-1/2 -translate-x-1/2 z-50 max-w-md w-[calc(100%-2rem)] rounded-2xl bg-[var(--text-primary)] text-[var(--bg)] px-4 py-3 text-xs font-semibold shadow-lg text-center cursor-pointer"
        >
          {toast.message}
        </div>
      )}
    </div>
  );
};
