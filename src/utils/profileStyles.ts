import { Box, Compass, Cpu, Flame, Sparkles, Sword, type LucideIcon } from 'lucide-react';
import type { ProfileAccentId, ProfileIconId } from '../types/launcher';

export interface ProfileAccentMeta {
  id: ProfileAccentId;
  label: string;
  swatchClass: string;
  tileClass: string;
  iconColorClass: string;
  borderActiveClass: string;
  bgActiveClass: string;
  glowStyle: string;
}

export const PROFILE_ACCENTS: ProfileAccentMeta[] = [
  {
    id: 'sky',
    label: 'Lód',
    swatchClass: 'bg-sky-400',
    tileClass: 'bg-sky-400/16 border-sky-300/35',
    iconColorClass: 'text-sky-300',
    borderActiveClass: 'border-sky-300/55',
    bgActiveClass: 'bg-sky-400/12',
    glowStyle: 'radial-gradient(ellipse 65% 50% at 15% 0%, rgba(56, 189, 248, 0.16), transparent 70%)',
  },
  {
    id: 'indigo',
    label: 'Indygo',
    swatchClass: 'bg-indigo-400',
    tileClass: 'bg-indigo-400/16 border-indigo-300/35',
    iconColorClass: 'text-indigo-300',
    borderActiveClass: 'border-indigo-300/55',
    bgActiveClass: 'bg-indigo-400/12',
    glowStyle: 'radial-gradient(ellipse 65% 50% at 15% 0%, rgba(129, 140, 248, 0.17), transparent 70%)',
  },
  {
    id: 'emerald',
    label: 'Szmaragd',
    swatchClass: 'bg-emerald-400',
    tileClass: 'bg-emerald-400/15 border-emerald-300/35',
    iconColorClass: 'text-emerald-300',
    borderActiveClass: 'border-emerald-300/55',
    bgActiveClass: 'bg-emerald-400/11',
    glowStyle: 'radial-gradient(ellipse 65% 50% at 15% 0%, rgba(52, 211, 153, 0.14), transparent 70%)',
  },
  {
    id: 'amber',
    label: 'Bursztyn',
    swatchClass: 'bg-amber-400',
    tileClass: 'bg-amber-400/15 border-amber-300/35',
    iconColorClass: 'text-amber-300',
    borderActiveClass: 'border-amber-300/55',
    bgActiveClass: 'bg-amber-400/11',
    glowStyle: 'radial-gradient(ellipse 65% 50% at 15% 0%, rgba(251, 191, 36, 0.14), transparent 70%)',
  },
  {
    id: 'rose',
    label: 'Karmazyn',
    swatchClass: 'bg-rose-400',
    tileClass: 'bg-rose-400/15 border-rose-300/35',
    iconColorClass: 'text-rose-300',
    borderActiveClass: 'border-rose-300/55',
    bgActiveClass: 'bg-rose-400/11',
    glowStyle: 'radial-gradient(ellipse 65% 50% at 15% 0%, rgba(251, 113, 133, 0.15), transparent 70%)',
  },
  {
    id: 'violet',
    label: 'Fiolet',
    swatchClass: 'bg-violet-400',
    tileClass: 'bg-violet-400/16 border-violet-300/35',
    iconColorClass: 'text-violet-300',
    borderActiveClass: 'border-violet-300/55',
    bgActiveClass: 'bg-violet-400/12',
    glowStyle: 'radial-gradient(ellipse 65% 50% at 15% 0%, rgba(167, 139, 250, 0.16), transparent 70%)',
  },
];

export const PROFILE_ICONS: Array<{
  id: ProfileIconId;
  label: string;
  Icon: LucideIcon;
}> = [
  { id: 'sparkles', label: 'Kwazar', Icon: Sparkles },
  { id: 'sword', label: 'Walka', Icon: Sword },
  { id: 'compass', label: 'Eksploracja', Icon: Compass },
  { id: 'cpu', label: 'Technologia', Icon: Cpu },
  { id: 'flame', label: 'Nether', Icon: Flame },
  { id: 'box', label: 'Klasyk', Icon: Box },
];

export function getProfileAccent(accent?: ProfileAccentId): ProfileAccentMeta {
  return PROFILE_ACCENTS.find((a) => a.id === accent) ?? PROFILE_ACCENTS[0];
}

export function getProfileIcon(icon?: ProfileIconId): LucideIcon {
  return PROFILE_ICONS.find((i) => i.id === icon)?.Icon ?? Sparkles;
}

export function getDefaultProfileStyle(profileId: string, loader: string): {
  icon: ProfileIconId;
  accent: ProfileAccentId;
} {
  if (profileId === 'fabric-1-21-4') return { icon: 'sparkles', accent: 'sky' };
  if (profileId === 'neoforge-1-21-1') return { icon: 'cpu', accent: 'indigo' };
  if (profileId === 'forge-1-20-1') return { icon: 'compass', accent: 'amber' };
  if (profileId === 'vanilla-1-21-4') return { icon: 'box', accent: 'emerald' };
  if (loader === 'fabric' || loader === 'quilt') return { icon: 'sparkles', accent: 'sky' };
  if (loader === 'neoforge') return { icon: 'cpu', accent: 'indigo' };
  if (loader === 'forge') return { icon: 'flame', accent: 'amber' };
  return { icon: 'box', accent: 'emerald' };
}
