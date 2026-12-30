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
    id: 'violet',
    label: 'Ametyst',
    swatchClass: 'bg-[#b68aff]',
    tileClass: 'bg-[#a875f5]/16 border-[#c59bf0]/32',
    iconColorClass: 'text-[#e0c8ff]',
    borderActiveClass: 'border-[#c59bf0]/50',
    bgActiveClass: 'bg-[#a875f5]/12',
    glowStyle: 'radial-gradient(ellipse 60% 48% at 14% 0%, rgba(168, 117, 245, 0.16), transparent 72%)',
  },
  {
    id: 'indigo',
    label: 'Irys',
    swatchClass: 'bg-[#8f88f8]',
    tileClass: 'bg-[#8f88f8]/15 border-[#a8a2fa]/30',
    iconColorClass: 'text-[#c9c5ff]',
    borderActiveClass: 'border-[#a8a2fa]/48',
    bgActiveClass: 'bg-[#8f88f8]/11',
    glowStyle: 'radial-gradient(ellipse 60% 48% at 14% 0%, rgba(143, 136, 248, 0.15), transparent 72%)',
  },
  {
    id: 'rose',
    label: 'Kwarc',
    swatchClass: 'bg-[#f4b0db]',
    tileClass: 'bg-[#f4b0db]/14 border-[#f9c9e8]/28',
    iconColorClass: 'text-[#fbd8ee]',
    borderActiveClass: 'border-[#f9c9e8]/45',
    bgActiveClass: 'bg-[#f4b0db]/10',
    glowStyle: 'radial-gradient(ellipse 60% 48% at 14% 0%, rgba(244, 176, 219, 0.14), transparent 72%)',
  },
  {
    id: 'sky',
    label: 'Kryształ',
    swatchClass: 'bg-[#a5b4fc]',
    tileClass: 'bg-[#a5b4fc]/14 border-[#c7d2fe]/28',
    iconColorClass: 'text-[#e0e7ff]',
    borderActiveClass: 'border-[#c7d2fe]/46',
    bgActiveClass: 'bg-[#a5b4fc]/10',
    glowStyle: 'radial-gradient(ellipse 60% 48% at 14% 0%, rgba(165, 180, 252, 0.14), transparent 72%)',
  },
  {
    id: 'emerald',
    label: 'Mięta',
    swatchClass: 'bg-[#6ee7b7]',
    tileClass: 'bg-[#34d399]/13 border-[#6ee7b7]/28',
    iconColorClass: 'text-[#a7f3d0]',
    borderActiveClass: 'border-[#6ee7b7]/45',
    bgActiveClass: 'bg-[#34d399]/10',
    glowStyle: 'radial-gradient(ellipse 60% 48% at 14% 0%, rgba(52, 211, 153, 0.12), transparent 72%)',
  },
  {
    id: 'amber',
    label: 'Blask',
    swatchClass: 'bg-[#fde68a]',
    tileClass: 'bg-[#fde68a]/12 border-[#fef08a]/26',
    iconColorClass: 'text-[#fef9c3]',
    borderActiveClass: 'border-[#fde68a]/42',
    bgActiveClass: 'bg-[#fde68a]/09',
    glowStyle: 'radial-gradient(ellipse 60% 48% at 14% 0%, rgba(253, 230, 138, 0.11), transparent 72%)',
  },
];

export const PROFILE_ICONS: Array<{
  id: ProfileIconId;
  label: string;
  Icon: LucideIcon;
}> = [
  { id: 'sparkles', label: 'Ametyst', Icon: Sparkles },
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
  if (profileId === 'fabric-1-21-4') return { icon: 'sparkles', accent: 'violet' };
  if (profileId === 'neoforge-1-21-1') return { icon: 'cpu', accent: 'indigo' };
  if (profileId === 'forge-1-20-1') return { icon: 'compass', accent: 'rose' };
  if (profileId === 'vanilla-1-21-4') return { icon: 'box', accent: 'emerald' };
  if (loader === 'fabric' || loader === 'quilt') return { icon: 'sparkles', accent: 'violet' };
  if (loader === 'neoforge') return { icon: 'cpu', accent: 'indigo' };
  if (loader === 'forge') return { icon: 'flame', accent: 'rose' };
  return { icon: 'box', accent: 'emerald' };
}
