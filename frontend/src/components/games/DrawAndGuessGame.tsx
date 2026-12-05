import { useEffect, useRef, useState } from 'react';
import { Eraser, Palette, Send, SkipForward } from 'lucide-react';
import type { DrawStroke, GameSessionView, RoomPlayer } from '../../types/game';

interface DrawGameProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
  onLiveAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

const COLORS = ['#2D2A4F', '#9B7BFF', '#EF4444', '#10B981', '#F59E0B', '#3B82F6'];

export function DrawAndGuessGame({
  session,
  players,
  currentUserId,
  onAction,
  onLiveAction,
}: DrawGameProps) {
  const drawerUserId = session.state.drawerUserId as number | null;
  const wordHint = (session.state.wordHint as string) ?? '_ _ _ _';
  const secretWord = session.state.secretWord as string | null;
  const strokes = (session.state.strokes as DrawStroke[]) ?? [];
  const guessedUserIds = (session.state.guessedUserIds as number[]) ?? [];
  const recentGuesses =
    (session.state.recentGuesses as Array<{ userId: number; text: string; correct: boolean }>) ?? [];

  const isDrawer = drawerUserId === currentUserId;
  const alreadyGuessed = guessedUserIds.includes(currentUserId);
  const drawerPlayer = players.find((p) => p.userId === drawerUserId);

  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const drawingRef = useRef(false);
  const lastPosRef = useRef<{ x: number; y: number } | null>(null);

  const [brushColor, setBrushColor] = useState(COLORS[0]);
  const [guessText, setGuessText] = useState('');

  // Sunucudan gelen strokes listesini kanvasa çiz
  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    ctx.fillStyle = '#FFFFFF';
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';

    for (const s of strokes) {
      ctx.strokeStyle = s.color || '#2D2A4F';
      ctx.lineWidth = s.width || 4;
      ctx.beginPath();
      ctx.moveTo(s.x0 * canvas.width, s.y0 * canvas.height);
      ctx.lineTo(s.x1 * canvas.width, s.y1 * canvas.height);
      ctx.stroke();
    }
  }, [strokes]);

  const getNormalizedPoint = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const canvas = canvasRef.current!;
    const rect = canvas.getBoundingClientRect();
    return {
      x: Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width)),
      y: Math.max(0, Math.min(1, (e.clientY - rect.top) / rect.height)),
    };
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!isDrawer || session.phase !== 'ACTIVE') return;
    e.currentTarget.setPointerCapture(e.pointerId);
    drawingRef.current = true;
    lastPosRef.current = getNormalizedPoint(e);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!drawingRef.current || !isDrawer || !lastPosRef.current) return;
    const next = getNormalizedPoint(e);
    const prev = lastPosRef.current;

    const canvas = canvasRef.current;
    const ctx = canvas?.getContext('2d');
    if (canvas && ctx) {
      ctx.strokeStyle = brushColor;
      ctx.lineWidth = 4;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(prev.x * canvas.width, prev.y * canvas.height);
      ctx.lineTo(next.x * canvas.width, next.y * canvas.height);
      ctx.stroke();
    }

    onLiveAction('DRAW_STROKE', {
      x0: prev.x,
      y0: prev.y,
      x1: next.x,
      y1: next.y,
      color: brushColor,
      width: 4,
    });
    lastPosRef.current = next;
  };

  const handlePointerUp = () => {
    drawingRef.current = false;
    lastPosRef.current = null;
  };

  const handleGuessSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!guessText.trim()) return;
    onAction('GUESS_WORD', { guess: guessText });
    setGuessText('');
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-[#F4EEFF] p-3.5">
        <div className="text-xs">
          <span className="text-[#2D2A4F]/70">Çizen: </span>
          <strong>{isDrawer ? 'Sensin!' : drawerPlayer?.username ?? 'Oyuncu'}</strong>
        </div>

        <div className="text-center">
          <span className="block text-[10px] uppercase tracking-wider text-[#2D2A4F]/60">
            {isDrawer ? 'Çizilecek Kelime' : 'Kelime İpucu'}
          </span>
          <strong className="text-base sm:text-lg tracking-[0.2em] text-[#9B7BFF]">
            {secretWord ?? wordHint}
          </strong>
        </div>

        {isDrawer && session.phase === 'ACTIVE' && (
          <button
            type="button"
            onClick={() => onAction('NEXT_ROUND', {})}
            className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-[#FFD97A] text-xs font-semibold"
          >
            <SkipForward className="w-3.5 h-3.5" />
            Turu Bitir
          </button>
        )}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        <div className="lg:col-span-2 space-y-2.5">
          <canvas
            ref={canvasRef}
            width={640}
            height={380}
            onPointerDown={handlePointerDown}
            onPointerMove={handlePointerMove}
            onPointerUp={handlePointerUp}
            onPointerCancel={handlePointerUp}
            className={`w-full aspect-[16/10] rounded-2xl border-2 border-[#9B7BFF]/20 bg-white touch-none ${
              isDrawer ? 'cursor-crosshair' : 'cursor-default'
            }`}
          />

          {isDrawer && session.phase === 'ACTIVE' && (
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-1.5">
                <Palette className="w-4 h-4 text-[#9B7BFF]" />
                {COLORS.map((color) => (
                  <button
                    key={color}
                    type="button"
                    onClick={() => setBrushColor(color)}
                    className={`w-7 h-7 rounded-full border-2 transition ${
                      brushColor === color ? 'border-[#2D2A4F] scale-110' : 'border-white'
                    }`}
                    style={{ backgroundColor: color }}
                  />
                ))}
              </div>
              <button
                type="button"
                onClick={() => onAction('CLEAR_CANVAS', {})}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-[#FFB8C8]/60 hover:bg-[#FFB8C8] text-xs font-semibold"
              >
                <Eraser className="w-3.5 h-3.5" />
                Temizle
              </button>
            </div>
          )}
        </div>

        <div className="rounded-2xl bg-[#F4EEFF]/70 p-4 flex flex-col justify-between gap-3">
          <div className="space-y-2">
            <h4 className="text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/70">
              Tahmin Akışı
            </h4>
            <div className="space-y-1.5 max-h-52 overflow-y-auto text-xs">
              {recentGuesses.length === 0 ? (
                <p className="text-[#2D2A4F]/55">Tahminler burada görünecek...</p>
              ) : (
                recentGuesses.map((g, idx) => {
                  const p = players.find((pl) => pl.userId === g.userId);
                  return (
                    <div
                      key={idx}
                      className={`px-2.5 py-1.5 rounded-xl ${
                        g.correct ? 'bg-[#A7F3D0] font-semibold' : 'bg-white'
                      }`}
                    >
                      <span className="text-[#9B7BFF] font-semibold mr-1">
                        {p?.username ?? 'Oyuncu'}:
                      </span>
                      <span>{g.text}</span>
                    </div>
                  );
                })
              )}
            </div>
          </div>

          {!isDrawer && session.phase === 'ACTIVE' && (
            <form onSubmit={handleGuessSubmit} className="flex gap-1.5">
              <input
                type="text"
                disabled={alreadyGuessed}
                value={guessText}
                onChange={(e) => setGuessText(e.target.value)}
                placeholder={alreadyGuessed ? 'Doğru bildin!' : 'Tahminini yaz...'}
                className="flex-1 rounded-xl bg-white px-3 py-2 text-xs focus:outline-none focus:ring-2 focus:ring-[#9B7BFF] disabled:opacity-60"
              />
              <button
                type="submit"
                disabled={alreadyGuessed}
                className="p-2 rounded-xl bg-[#9B7BFF] text-white disabled:opacity-50"
              >
                <Send className="w-3.5 h-3.5" />
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
