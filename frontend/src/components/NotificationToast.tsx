import { useCallback, useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { BellRing, Gamepad2, LogIn, X } from 'lucide-react';
import { notificationSocket } from '../services/notificationSocket';
import { useAppStore } from '../store/useAppStore';
import type { RoomInviteNotification } from '../types/game';

interface ActiveToast {
  id: string;
  invite: RoomInviteNotification;
}

const AUTO_DISMISS_MS = 25000;

export function NotificationToast() {
  const navigate = useNavigate();
  const token = useAppStore((s) => s.token);
  const user = useAppStore((s) => s.user);
  const currentRoom = useAppStore((s) => s.currentRoom);
  const leaveRoom = useAppStore((s) => s.leaveRoom);

  const [toasts, setToasts] = useState<ActiveToast[]>([]);
  const timersRef = useRef<Map<string, number>>(new Map());

  const dismissToast = useCallback((id: string) => {
    const existingTimer = timersRef.current.get(id);
    if (existingTimer !== undefined) {
      window.clearTimeout(existingTimer);
      timersRef.current.delete(id);
    }
    setToasts((prev) => prev.filter((item) => item.id !== id));
  }, []);

  useEffect(() => {
    if (!token || !user) {
      notificationSocket.disconnect();
      return;
    }

    notificationSocket.connect({
      token,
      onNotification: (notification) => {
        if (notification.type !== 'ROOM_INVITE') return;
        const id = `${notification.roomCode}-${notification.timestamp || Date.now()}`;

        setToasts((prev) => {
          const withoutSameRoom = prev.filter(
            (item) => item.invite.roomCode !== notification.roomCode
          );
          return [{ id, invite: notification }, ...withoutSameRoom].slice(0, 3);
        });

        const timerId = window.setTimeout(() => {
          dismissToast(id);
        }, AUTO_DISMISS_MS);
        timersRef.current.set(id, timerId);
      },
    });

    return () => {
      notificationSocket.disconnect();
    };
  }, [token, user, dismissToast]);

  useEffect(() => {
    const timers = timersRef.current;
    return () => {
      timers.forEach((timerId) => window.clearTimeout(timerId));
      timers.clear();
    };
  }, []);

  const handleJoinInvite = async (toast: ActiveToast) => {
    dismissToast(toast.id);
    const targetPath =
      toast.invite.invitePath || `/join/${encodeURIComponent(toast.invite.roomCode)}`;
    if (currentRoom && currentRoom.roomCode !== toast.invite.roomCode) {
      await leaveRoom();
    }
    navigate(targetPath);
  };

  if (toasts.length === 0) return null;

  return (
    <div
      aria-live="polite"
      className="fixed top-20 right-4 left-4 sm:left-auto sm:w-96 z-50 flex flex-col gap-3 pointer-events-none"
    >
      {toasts.map((toast) => {
        const { invite } = toast;
        return (
          <div
            key={toast.id}
            role="status"
            className="pointer-events-auto rounded-2xl bg-white/95 backdrop-blur-md border-2 border-[#9B7BFF]/35 shadow-xl p-4 flex flex-col gap-3 text-[#2D2A4F]"
          >
            <div className="flex items-start justify-between gap-2.5">
              <div className="flex items-start gap-2.5 min-w-0">
                <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-[#9B7BFF] to-[#FFB8C8] text-white flex items-center justify-center shrink-0 shadow-xs">
                  <BellRing className="w-5 h-5" />
                </div>
                <div className="min-w-0">
                  <p className="text-[11px] font-bold uppercase tracking-wide text-[#9B7BFF]">
                    Canlı Oyun Daveti
                  </p>
                  <p className="text-sm font-semibold leading-snug">
                    <span className="font-bold">{invite.fromUsername}</span> seni odaya davet
                    etti!
                  </p>
                  <div className="mt-1 flex flex-wrap items-center gap-1.5 text-xs text-[#2D2A4F]/75">
                    <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-lg bg-[#F4EEFF] font-semibold text-[#2D2A4F]">
                      <Gamepad2 className="w-3.5 h-3.5 text-[#9B7BFF]" />
                      {invite.gameName}
                    </span>
                    <code className="px-2 py-0.5 rounded-lg bg-[#FFD97A]/55 font-bold text-[11px]">
                      {invite.roomCode}
                    </code>
                  </div>
                </div>
              </div>

              <button
                type="button"
                onClick={() => dismissToast(toast.id)}
                aria-label="Bildirimi kapat"
                className="p-1.5 rounded-lg text-[#2D2A4F]/50 hover:text-[#2D2A4F] hover:bg-[#F4EEFF] transition shrink-0"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="flex items-center justify-end gap-2">
              <button
                type="button"
                onClick={() => dismissToast(toast.id)}
                className="px-3 py-1.5 rounded-xl bg-[#F4EEFF] text-[#2D2A4F]/80 text-xs font-semibold hover:bg-[#E7DCFF] transition"
              >
                Kapat
              </button>
              <button
                type="button"
                onClick={() => void handleJoinInvite(toast)}
                className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-semibold hover:brightness-105 transition shadow-xs cursor-pointer"
              >
                <LogIn className="w-3.5 h-3.5" />
                Odaya Katıl
              </button>
            </div>
          </div>
        );
      })}
    </div>
  );
}
