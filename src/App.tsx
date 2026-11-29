import React, { useCallback, useEffect, useState } from 'react';
import { AppShell, TopTab } from './components/AppShell';
import { ParrotProvider, useParrot } from './context/ParrotContext';
import { BirdDetailScreen, BirdDetailTab } from './screens/BirdDetailScreen';
import { BirdFormScreen, BirdsScreen } from './screens/BirdsScreens';
import {
  FoodDetailScreen,
  GuidesInitialTab,
  GuidesScreen,
  ScientificSourcesScreen,
  SpeciesDetailScreen,
} from './screens/GuidesScreens';
import {
  FirstAidScreen,
  HealthChecklistScreen,
  MedicationFormScreen,
  VetOrderFormScreen,
  VetVisitFormScreen,
} from './screens/HealthScreens';
import { HomeScreen } from './screens/HomeScreen';
import { MagazineScreen } from './screens/MagazineScreen';
import { OnboardingScreen } from './screens/OnboardingScreen';
import { AddReminderScreen, RemindersScreen } from './screens/RemindersScreens';
import {
  BatteryGuideScreen,
  MoreScreen,
  PremiumScreen,
  ReportsScreen,
  SettingsScreen,
} from './screens/ReportsMoreSettingsScreens';
import { BreedingScreen, TrainingScreen } from './screens/TrainingBreedingScreens';

type AppRoute =
  | { name: 'home' }
  | { name: 'birds' }
  | { name: 'bird_add' }
  | { name: 'bird_edit'; birdId: string }
  | { name: 'bird_detail'; birdId: string; tab?: BirdDetailTab }
  | { name: 'reminders' }
  | { name: 'reminder_add' }
  | { name: 'guides'; tab?: GuidesInitialTab }
  | { name: 'species_detail'; speciesId: string }
  | { name: 'food_detail'; foodId: string }
  | { name: 'scientific_sources' }
  | { name: 'checklist' }
  | { name: 'first_aid' }
  | { name: 'vet_visit_add'; birdId: string }
  | { name: 'medication_add'; birdId: string }
  | { name: 'vet_order_add'; birdId: string }
  | { name: 'training'; birdId: string }
  | { name: 'breeding'; birdId: string }
  | { name: 'magazine' }
  | { name: 'more' }
  | { name: 'reports'; birdId?: string }
  | { name: 'premium' }
  | { name: 'settings' }
  | { name: 'battery_guide' };

function routeToHash(route: AppRoute): string {
  switch (route.name) {
    case 'home':
      return '#/home';
    case 'birds':
      return '#/birds';
    case 'bird_add':
      return '#/birds/add';
    case 'bird_edit':
      return `#/birds/${encodeURIComponent(route.birdId)}/edit`;
    case 'bird_detail':
      return `#/birds/${encodeURIComponent(route.birdId)}${route.tab ? `?tab=${route.tab}` : ''}`;
    case 'reminders':
      return '#/reminders';
    case 'reminder_add':
      return '#/reminders/add';
    case 'guides':
      return `#/guides${route.tab ? `?tab=${route.tab}` : ''}`;
    case 'species_detail':
      return `#/guides/species/${encodeURIComponent(route.speciesId)}`;
    case 'food_detail':
      return `#/guides/foods/${encodeURIComponent(route.foodId)}`;
    case 'scientific_sources':
      return '#/guides/sources';
    case 'checklist':
      return '#/health/checklist';
    case 'first_aid':
      return '#/health/first-aid';
    case 'vet_visit_add':
      return `#/birds/${encodeURIComponent(route.birdId)}/vet-visit/add`;
    case 'medication_add':
      return `#/birds/${encodeURIComponent(route.birdId)}/medication/add`;
    case 'vet_order_add':
      return `#/birds/${encodeURIComponent(route.birdId)}/vet-order/add`;
    case 'training':
      return `#/birds/${encodeURIComponent(route.birdId)}/training`;
    case 'breeding':
      return `#/birds/${encodeURIComponent(route.birdId)}/breeding`;
    case 'magazine':
      return '#/magazine';
    case 'more':
      return '#/more';
    case 'reports':
      return `#/reports${route.birdId ? `?birdId=${encodeURIComponent(route.birdId)}` : ''}`;
    case 'premium':
      return '#/premium';
    case 'settings':
      return '#/settings';
    case 'battery_guide':
      return '#/settings/battery';
  }
}

function parseHash(rawHash: string): AppRoute {
  const clean = rawHash.replace(/^#/, '') || '/home';
  const [pathPart, queryPart] = clean.split('?');
  const params = new URLSearchParams(queryPart ?? '');
  const segs = pathPart.split('/').filter(Boolean).map(decodeURIComponent);

  if (segs.length === 0 || segs[0] === 'home') return { name: 'home' };
  if (segs[0] === 'birds') {
    if (segs.length === 1) return { name: 'birds' };
    if (segs[1] === 'add') return { name: 'bird_add' };
    const birdId = segs[1];
    if (segs[2] === 'edit') return { name: 'bird_edit', birdId };
    if (segs[2] === 'vet-visit' && segs[3] === 'add') return { name: 'vet_visit_add', birdId };
    if (segs[2] === 'medication' && segs[3] === 'add') return { name: 'medication_add', birdId };
    if (segs[2] === 'vet-order' && segs[3] === 'add') return { name: 'vet_order_add', birdId };
    if (segs[2] === 'training') return { name: 'training', birdId };
    if (segs[2] === 'breeding') return { name: 'breeding', birdId };
    const tab = params.get('tab') as BirdDetailTab | null;
    return { name: 'bird_detail', birdId, tab: tab ?? undefined };
  }
  if (segs[0] === 'reminders') {
    if (segs[1] === 'add') return { name: 'reminder_add' };
    return { name: 'reminders' };
  }
  if (segs[0] === 'guides') {
    if (segs[1] === 'species' && segs[2]) return { name: 'species_detail', speciesId: segs[2] };
    if (segs[1] === 'foods' && segs[2]) return { name: 'food_detail', foodId: segs[2] };
    if (segs[1] === 'sources') return { name: 'scientific_sources' };
    const tab = params.get('tab') as GuidesInitialTab | null;
    return { name: 'guides', tab: tab ?? undefined };
  }
  if (segs[0] === 'health') {
    if (segs[1] === 'checklist') return { name: 'checklist' };
    if (segs[1] === 'first-aid') return { name: 'first_aid' };
  }
  if (segs[0] === 'magazine') return { name: 'magazine' };
  if (segs[0] === 'more') return { name: 'more' };
  if (segs[0] === 'reports') {
    return { name: 'reports', birdId: params.get('birdId') ?? undefined };
  }
  if (segs[0] === 'premium') return { name: 'premium' };
  if (segs[0] === 'settings') {
    if (segs[1] === 'battery') return { name: 'battery_guide' };
    return { name: 'settings' };
  }
  return { name: 'home' };
}

function getRouteMeta(route: AppRoute): { title: string; tab: TopTab; isTopLevel: boolean } {
  switch (route.name) {
    case 'home':
      return { title: 'طوطی‌یار', tab: 'home', isTopLevel: true };
    case 'birds':
      return { title: 'پرنده‌های من', tab: 'birds', isTopLevel: true };
    case 'bird_add':
      return { title: 'افزودن پرنده', tab: 'birds', isTopLevel: false };
    case 'bird_edit':
      return { title: 'ویرایش پروفایل پرنده', tab: 'birds', isTopLevel: false };
    case 'bird_detail':
      return { title: 'پرونده پرنده', tab: 'birds', isTopLevel: false };
    case 'reminders':
      return { title: 'یادآورها', tab: 'reminders', isTopLevel: true };
    case 'reminder_add':
      return { title: 'یادآور جدید', tab: 'reminders', isTopLevel: false };
    case 'guides':
      return { title: 'راهنمای طوطی‌شناسی', tab: 'guides', isTopLevel: true };
    case 'species_detail':
      return { title: 'راهنمای گونه', tab: 'guides', isTopLevel: false };
    case 'food_detail':
      return { title: 'بررسی خوراکی', tab: 'guides', isTopLevel: false };
    case 'scientific_sources':
      return { title: 'منابع علمی', tab: 'guides', isTopLevel: false };
    case 'checklist':
      return { title: 'بررسی علائم بیماری', tab: 'guides', isTopLevel: false };
    case 'first_aid':
      return { title: 'کمک‌های اولیه اورژانسی', tab: 'guides', isTopLevel: false };
    case 'vet_visit_add':
      return { title: 'ثبت ویزیت دامپزشک', tab: 'birds', isTopLevel: false };
    case 'medication_add':
      return { title: 'افزودن دارو یا مکمل', tab: 'birds', isTopLevel: false };
    case 'vet_order_add':
      return { title: 'دستور جدید دامپزشک', tab: 'birds', isTopLevel: false };
    case 'training':
      return { title: 'آموزش و دایره لغات', tab: 'more', isTopLevel: false };
    case 'breeding':
      return { title: 'تولیدمثل و تخم‌گذاری', tab: 'more', isTopLevel: false };
    case 'magazine':
      return { title: 'مجله روزانه طوطی‌سانان', tab: 'guides', isTopLevel: false };
    case 'more':
      return { title: 'امکانات بیشتر', tab: 'more', isTopLevel: true };
    case 'reports':
      return { title: 'گزارش دامپزشک و پشتیبان', tab: 'more', isTopLevel: false };
    case 'premium':
      return { title: 'طوطی‌یار ویژه', tab: 'more', isTopLevel: false };
    case 'settings':
      return { title: 'تنظیمات و حریم خصوصی', tab: 'more', isTopLevel: false };
    case 'battery_guide':
      return { title: 'راهنمای تنظیمات باتری', tab: 'more', isTopLevel: false };
  }
}

const ParrotRouter: React.FC = () => {
  const { settings } = useParrot();
  const [route, setRoute] = useState<AppRoute>(() =>
    typeof window !== 'undefined' ? parseHash(window.location.hash) : { name: 'home' }
  );

  useEffect(() => {
    const onHashChange = () => {
      setRoute(parseHash(window.location.hash));
    };
    window.addEventListener('hashchange', onHashChange);
    return () => window.removeEventListener('hashchange', onHashChange);
  }, []);

  const navigate = useCallback((next: AppRoute) => {
    const hash = routeToHash(next);
    if (window.location.hash !== hash) {
      window.location.hash = hash;
    } else {
      setRoute(next);
    }
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }, []);

  const goBack = useCallback(() => {
    if (window.history.length > 1) {
      window.history.back();
    } else {
      navigate({ name: 'home' });
    }
  }, [navigate]);

  if (!settings.onboardingDone && route.name !== 'bird_add') {
    return (
      <OnboardingScreen
        onAddFirstBird={() => navigate({ name: 'bird_add' })}
        onFinishDemo={() => navigate({ name: 'home' })}
      />
    );
  }

  const meta = getRouteMeta(route);

  return (
    <AppShell
      title={meta.title}
      activeTab={meta.tab}
      isTopLevel={meta.isTopLevel}
      isMagazineScreen={route.name === 'magazine'}
      onBack={goBack}
      onNavigateTab={(tab) => navigate({ name: tab })}
    >
      {route.name === 'home' && (
        <HomeScreen
          onOpenBirdDetail={(birdId) => navigate({ name: 'bird_detail', birdId })}
          onAddBird={() => navigate({ name: 'bird_add' })}
          onOpenGuidesFood={() => navigate({ name: 'guides', tab: 'foods' })}
          onOpenChecklist={() => navigate({ name: 'checklist' })}
          onOpenReminders={() => navigate({ name: 'reminders' })}
          onOpenMagazine={() => navigate({ name: 'magazine' })}
        />
      )}

      {route.name === 'birds' && (
        <BirdsScreen
          onOpenBirdDetail={(birdId) => navigate({ name: 'bird_detail', birdId })}
          onAddBird={() => navigate({ name: 'bird_add' })}
          onOpenPremium={() => navigate({ name: 'premium' })}
        />
      )}

      {route.name === 'bird_add' && (
        <BirdFormScreen
          onSaved={(savedId) => navigate({ name: 'bird_detail', birdId: savedId })}
          onCancel={goBack}
        />
      )}

      {route.name === 'bird_edit' && (
        <BirdFormScreen
          birdId={route.birdId}
          onSaved={(savedId) => navigate({ name: 'bird_detail', birdId: savedId })}
          onCancel={goBack}
        />
      )}

      {route.name === 'bird_detail' && (
        <BirdDetailScreen
          birdId={route.birdId}
          initialTab={route.tab}
          onEditBird={(birdId) => navigate({ name: 'bird_edit', birdId })}
          onDeleted={() => navigate({ name: 'birds' })}
          onAddVetVisit={(birdId) => navigate({ name: 'vet_visit_add', birdId })}
          onAddMedication={(birdId) => navigate({ name: 'medication_add', birdId })}
          onAddVetOrder={(birdId) => navigate({ name: 'vet_order_add', birdId })}
          onOpenChecklist={() => navigate({ name: 'checklist' })}
          onOpenTraining={(birdId) => navigate({ name: 'training', birdId })}
          onOpenBreeding={(birdId) => navigate({ name: 'breeding', birdId })}
          onOpenReports={(birdId) => navigate({ name: 'reports', birdId })}
          onOpenPremium={() => navigate({ name: 'premium' })}
        />
      )}

      {route.name === 'reminders' && (
        <RemindersScreen
          onAddReminder={() => navigate({ name: 'reminder_add' })}
          onOpenPremium={() => navigate({ name: 'premium' })}
        />
      )}

      {route.name === 'reminder_add' && (
        <AddReminderScreen
          onSaved={() => navigate({ name: 'reminders' })}
          onCancel={goBack}
        />
      )}

      {route.name === 'guides' && (
        <GuidesScreen
          initialTab={route.tab}
          onOpenSpecies={(speciesId) => navigate({ name: 'species_detail', speciesId })}
          onOpenFood={(foodId) => navigate({ name: 'food_detail', foodId })}
          onOpenChecklist={() => navigate({ name: 'checklist' })}
          onOpenFirstAid={() => navigate({ name: 'first_aid' })}
          onOpenMagazine={() => navigate({ name: 'magazine' })}
          onOpenSources={() => navigate({ name: 'scientific_sources' })}
          onOpenPremium={() => navigate({ name: 'premium' })}
        />
      )}

      {route.name === 'species_detail' && <SpeciesDetailScreen speciesId={route.speciesId} />}
      {route.name === 'food_detail' && <FoodDetailScreen foodId={route.foodId} />}
      {route.name === 'scientific_sources' && <ScientificSourcesScreen />}
      {route.name === 'checklist' && (
        <HealthChecklistScreen onOpenFirstAid={() => navigate({ name: 'first_aid' })} />
      )}
      {route.name === 'first_aid' && <FirstAidScreen />}

      {route.name === 'vet_visit_add' && (
        <VetVisitFormScreen
          birdId={route.birdId}
          onSaved={() => navigate({ name: 'bird_detail', birdId: route.birdId, tab: 'health' })}
          onCancel={goBack}
        />
      )}

      {route.name === 'medication_add' && (
        <MedicationFormScreen
          birdId={route.birdId}
          onSaved={() => navigate({ name: 'bird_detail', birdId: route.birdId, tab: 'health' })}
          onCancel={goBack}
        />
      )}

      {route.name === 'vet_order_add' && (
        <VetOrderFormScreen
          birdId={route.birdId}
          onSaved={() => navigate({ name: 'bird_detail', birdId: route.birdId, tab: 'health' })}
          onCancel={goBack}
        />
      )}

      {route.name === 'training' && <TrainingScreen birdId={route.birdId} />}
      {route.name === 'breeding' && (
        <BreedingScreen
          birdId={route.birdId}
          onOpenPremium={() => navigate({ name: 'premium' })}
        />
      )}

      {route.name === 'magazine' && <MagazineScreen />}

      {route.name === 'more' && (
        <MoreScreen
          onOpenTraining={(birdId) => navigate({ name: 'training', birdId })}
          onOpenBreeding={(birdId) => navigate({ name: 'breeding', birdId })}
          onOpenReports={() => navigate({ name: 'reports' })}
          onOpenPremium={() => navigate({ name: 'premium' })}
          onOpenSettings={() => navigate({ name: 'settings' })}
        />
      )}

      {route.name === 'reports' && (
        <ReportsScreen
          initialBirdId={route.birdId}
          onUpgradeClick={() => navigate({ name: 'premium' })}
        />
      )}

      {route.name === 'premium' && <PremiumScreen />}

      {route.name === 'settings' && (
        <SettingsScreen
          onOpenReports={() => navigate({ name: 'reports' })}
          onOpenBatteryGuide={() => navigate({ name: 'battery_guide' })}
        />
      )}

      {route.name === 'battery_guide' && <BatteryGuideScreen />}
    </AppShell>
  );
};

export const App: React.FC = () => (
  <ParrotProvider>
    <ParrotRouter />
  </ParrotProvider>
);

export default App;
