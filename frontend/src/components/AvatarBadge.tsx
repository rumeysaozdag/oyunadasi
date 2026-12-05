import { useAppStore } from '../store/useAppStore';

interface AvatarBadgeProps {
  avatarId: string;
  size?: 'sm' | 'md' | 'lg';
}

const sizeClasses = {
  sm: 'w-8 h-8 text-base rounded-xl',
  md: 'w-11 h-11 text-xl rounded-2xl',
  lg: 'w-16 h-16 text-3xl rounded-2xl',
};

export function AvatarBadge({ avatarId, size = 'md' }: AvatarBadgeProps) {
  const avatars = useAppStore((s) => s.avatars);
  const avatar = avatars.find((a) => a.id === avatarId) ?? avatars[0];

  return (
    <div
      className={`${sizeClasses[size]} flex items-center justify-center shrink-0 shadow-xs border border-white/70`}
      style={{ backgroundColor: avatar?.bgColor ?? '#A7F3D0' }}
      title={avatar?.label ?? 'Avatar'}
    >
      <span role="img" aria-label={avatar?.label ?? 'Avatar'}>
        {avatar?.emoji ?? '🐢'}
      </span>
    </div>
  );
}
