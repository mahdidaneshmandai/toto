import React from 'react';
import {
  AlertTriangle,
  Bath,
  Bell,
  Brush,
  CheckCircle2,
  ClipboardList,
  DoorOpen,
  Droplets,
  Feather,
  Gamepad2,
  HeartPulse,
  Hospital,
  Pill,
  Scissors,
  Sparkles,
  Stethoscope,
  Utensils,
  Volume2,
  Wind,
  Zap,
} from 'lucide-react';
import { CareType, ReminderKind } from '../types/models';

export const ParrotFootIcon: React.FC<{ className?: string }> = ({ className = 'w-6 h-6' }) => (
  <svg
    viewBox="0 0 24 24"
    fill="currentColor"
    className={className}
    aria-hidden="true"
  >
    <path d="M10.5,2.5 C10.5,2.0 11.0,1.5 12.0,1.5 C13.0,1.5 13.5,2.0 13.5,2.5 L13.5,9.5 L10.5,9.5 Z" />
    <path d="M12,8.5 C13.8,8.5 15,9.7 15,11.3 C15,12.8 13.8,14.0 12,14.0 C10.2,14.0 9,12.8 9,11.3 C9,9.7 10.2,8.5 12,8.5 Z" />
    <path d="M10.2,10.5 L6.2,6.4 C5.4,5.6 4.0,5.5 3.2,6.3 C2.8,6.7 2.5,7.4 2.7,8.1 C3.1,7.6 3.8,7.4 4.5,7.8 L8.8,12.1 Z" />
    <path d="M13.8,10.5 L17.8,6.4 C18.6,5.6 20.0,5.5 20.8,6.3 C21.2,6.7 21.5,7.4 21.3,8.1 C20.9,7.6 20.2,7.4 19.5,7.8 L15.2,12.1 Z" />
    <path d="M10.2,12.6 L6.0,17.2 C5.2,18.1 5.1,19.4 5.9,20.2 C6.4,20.7 7.1,21.0 7.8,20.8 C7.3,20.3 7.1,19.6 7.5,18.9 L11.5,14.0 Z" />
    <path d="M13.8,12.6 L18.0,17.2 C18.8,18.1 18.9,19.4 18.1,20.2 C17.6,20.7 16.9,21.0 16.2,20.8 C16.7,20.3 16.9,19.6 16.5,18.9 L12.5,14.0 Z" />
  </svg>
);

export const CareTypeIcon: React.FC<{ type: CareType; className?: string }> = ({
  type,
  className = 'w-5 h-5',
}) => {
  switch (type) {
    case CareType.FED:
    case CareType.ATE_WELL:
      return <Utensils className={className} />;
    case CareType.WATER:
      return <Droplets className={className} />;
    case CareType.CAGE_CLEANED:
      return <Brush className={className} />;
    case CareType.OUT_OF_CAGE:
      return <DoorOpen className={className} />;
    case CareType.BATH:
      return <Bath className={className} />;
    case CareType.MEDICATION:
      return <Pill className={className} />;
    case CareType.NORMAL_DROPPINGS:
      return <CheckCircle2 className={className} />;
    case CareType.ACTIVE:
      return <Zap className={className} />;
    case CareType.LETHARGIC:
      return <HeartPulse className={className} />;
    case CareType.ABNORMAL_DROPPINGS:
      return <AlertTriangle className={className} />;
    case CareType.RESPIRATORY_SIGN:
      return <Wind className={className} />;
    case CareType.FLUFFED_FEATHERS:
      return <Feather className={className} />;
    case CareType.VOCAL:
      return <Volume2 className={className} />;
    case CareType.PLAYED:
      return <Gamepad2 className={className} />;
    default:
      return <Sparkles className={className} />;
  }
};

export const ReminderKindIcon: React.FC<{ kind: ReminderKind; className?: string }> = ({
  kind,
  className = 'w-5 h-5',
}) => {
  switch (kind) {
    case ReminderKind.FEED:
      return <Utensils className={className} />;
    case ReminderKind.WATER:
      return <Droplets className={className} />;
    case ReminderKind.CAGE:
      return <Brush className={className} />;
    case ReminderKind.MEDICATION:
      return <Pill className={className} />;
    case ReminderKind.VET:
      return <Hospital className={className} />;
    case ReminderKind.NAILS:
      return <Scissors className={className} />;
    case ReminderKind.CUSTOM:
    default:
      return <Bell className={className} />;
  }
};

export const VetBadgeIcon: React.FC<{ className?: string }> = ({ className = 'w-5 h-5' }) => (
  <Stethoscope className={className} />
);

export const OrdersIcon: React.FC<{ className?: string }> = ({ className = 'w-5 h-5' }) => (
  <ClipboardList className={className} />
);
