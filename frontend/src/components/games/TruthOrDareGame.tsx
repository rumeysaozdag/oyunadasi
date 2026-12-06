import { useState } from 'react';
import {
  ArrowRight,
  Flame,
  History,
  MessageCircleHeart,
  Send,
  SkipForward,
  Sparkles,
  ThumbsUp,
} from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

interface HistoryEntry {
  round: number;
  userId: number | null;
  mode: 'TRUTH' | 'DARE' | null;
  prompt: string | null;
  response: string | null;
  skipped: boolean;
  likes: number;
}

export function TruthOrDareGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const activeUserId = (session.state.activeUserId as number | null) ?? session.turnUserId;
  const step = (session.state.step as 'CHOOSE' | 'RESPOND' | 'VOTE') ?? 'CHOOSE';
  const selectedMode = (session.state.selectedMode as 'TRUTH' | 'DARE' | null) ?? null;
  const currentPrompt = (session.state.currentPrompt as string | null) ?? null;
  const currentResponse = (session.state.currentResponse as string | null) ?? null;
  const votedUserIds = (session.state.votedUserIds as number[]) ?? [];
  const hasVoted = Boolean(session.state.hasVoted);
  const likesCount = (session.state.likesCount as number) ?? 0;
  const history = (session.state.history as HistoryEntry[]) ?? [];

  const isMyTurn = activeUserId === currentUserId;
  const isHost = currentUserId === hostUserId;
  const isActive = session.phase === 'ACTIVE';
  const activePlayer = players.find((p) => p.userId === activeUserId);
  const totalVoters = Math.max(1, players.length - 1);

  const [responseText, setResponseText] = useState('');

  const handleResponseSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!responseText.trim() || !isMyTurn || step !== 'RESPOND' || !isActive) return;
    onAction('COMPLETE_PROMPT', { response: responseText.trim() });
    setResponseText('');
  };

  return (
    <div className="space-y-5 text-[#2D2A4F]">
      {/* Üst Bilgi Çubuğu */}
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-[#F4EEFF] px-4 py-3 text-xs">
        <div>
          <span className="text-[#2D2A4F]/70">Sahne Sırası: </span>
          <strong className="text-[#9B7BFF]">
            {isMyTurn ? 'Sensin!' : activePlayer?.username ?? 'Oyuncu'}
          </strong>
        </div>

        <span className="px-3 py-1 rounded-full bg-white font-bold text-[#2D2A4F]">
          {!isActive
            ? 'Oyun Tamamlandı'
            : step === 'CHOOSE'
              ? '1. Seçim Aşaması'
              : step === 'RESPOND'
                ? '2. Yanıt Aşaması'
                : '3. Oylama Aşaması'}
        </span>
      </div>

      {/* Aktif Tur Alanı */}
      {isActive && (
        <div className="rounded-2xl bg-gradient-to-br from-[#F4EEFF] via-white to-[#FFF7DF] border-2 border-[#9B7BFF]/25 p-5 sm:p-6 space-y-4">
          {/* ADIM 1: SEÇİM */}
          {step === 'CHOOSE' && (
            <div className="space-y-4 text-center">
              <div className="space-y-1">
                <h3 className="text-lg font-extrabold">
                  {isMyTurn
                    ? 'Seçimini Yap: Doğruluk mu, Cesaret mi?'
                    : `${activePlayer?.username ?? 'Oyuncu'} kararını veriyor...`}
                </h3>
                <p className="text-xs text-[#2D2A4F]/70">
                  Tamamlanan her görev +40 puan, arkadaşlarının her beğenisi +15 bonus puan kazandırır!
                </p>
              </div>

              {isMyTurn ? (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 max-w-lg mx-auto">
                  <button
                    type="button"
                    onClick={() => onAction('CHOOSE_MODE', { mode: 'TRUTH' })}
                    className="flex flex-col items-center gap-2 p-5 rounded-2xl bg-[#A7F3D0]/70 hover:bg-[#A7F3D0] border-2 border-emerald-300 transition shadow-xs"
                  >
                    <MessageCircleHeart className="w-7 h-7 text-emerald-800" />
                    <span className="text-base font-extrabold">Doğruluk 💬</span>
                    <span className="text-[11px] text-[#2D2A4F]/75">Samimi ve eğlenceli sorular</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => onAction('CHOOSE_MODE', { mode: 'DARE' })}
                    className="flex flex-col items-center gap-2 p-5 rounded-2xl bg-[#FFB8C8]/75 hover:bg-[#FFB8C8] border-2 border-rose-300 transition shadow-xs"
                  >
                    <Flame className="w-7 h-7 text-rose-700" />
                    <span className="text-base font-extrabold">Cesaret 🔥</span>
                    <span className="text-[11px] text-[#2D2A4F]/75">Yaratıcı ve neşeli meydan okumalar</span>
                  </button>
                </div>
              ) : (
                <div className="inline-flex items-center gap-2 px-4 py-2 rounded-full bg-[#F4EEFF] text-xs font-semibold text-[#9B7BFF]">
                  <Sparkles className="w-4 h-4" />
                  Seçim bekleniyor...
                </div>
              )}
            </div>
          )}

          {/* ADIM 2: YANIT */}
          {step === 'RESPOND' && (
            <div className="space-y-4">
              <div className="flex items-center justify-between gap-2">
                <span
                  className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-bold ${
                    selectedMode === 'DARE'
                      ? 'bg-[#FFB8C8] text-[#2D2A4F]'
                      : 'bg-[#A7F3D0] text-[#2D2A4F]'
                  }`}
                >
                  {selectedMode === 'DARE' ? (
                    <>
                      <Flame className="w-3.5 h-3.5" />
                      Cesaret 🔥
                    </>
                  ) : (
                    <>
                      <MessageCircleHeart className="w-3.5 h-3.5" />
                      Doğruluk 💬
                    </>
                  )}
                </span>

                {isMyTurn && (
                  <button
                    type="button"
                    onClick={() => onAction('SKIP_PROMPT', {})}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-[#FFD97A] hover:brightness-95 text-xs font-semibold transition"
                  >
                    <SkipForward className="w-3.5 h-3.5" />
                    Pas Geç (+0)
                  </button>
                )}
              </div>

              <div className="rounded-2xl bg-white border border-[#9B7BFF]/20 p-5 text-center">
                <p className="text-base sm:text-lg font-bold leading-relaxed">{currentPrompt}</p>
              </div>

              {isMyTurn ? (
                <form onSubmit={handleResponseSubmit} className="space-y-2.5">
                  <textarea
                    rows={3}
                    maxLength={300}
                    value={responseText}
                    onChange={(e) => setResponseText(e.target.value)}
                    placeholder="Yanıtını veya meydan okuma notunu buraya yaz..."
                    className="w-full rounded-2xl bg-white border-2 border-[#9B7BFF]/25 px-4 py-3 text-sm focus:outline-none focus:ring-2 focus:ring-[#9B7BFF] resize-none"
                  />
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-[11px] text-[#2D2A4F]/60">
                      {responseText.length}/300 karakter
                    </span>
                    <button
                      type="submit"
                      disabled={!responseText.trim()}
                      className="inline-flex items-center gap-1.5 px-5 py-2.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-bold hover:brightness-105 disabled:opacity-50 transition"
                    >
                      <Send className="w-3.5 h-3.5" />
                      Tamamla (+40 Puan)
                    </button>
                  </div>
                </form>
              ) : (
                <p className="text-center text-xs font-semibold text-[#2D2A4F]/70">
                  {activePlayer?.username ?? 'Oyuncu'} yanıtını hazırlıyor...
                </p>
              )}
            </div>
          )}

          {/* ADIM 3: OYLAMA */}
          {step === 'VOTE' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span
                  className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-bold ${
                    selectedMode === 'DARE' ? 'bg-[#FFB8C8]' : 'bg-[#A7F3D0]'
                  }`}
                >
                  {selectedMode === 'DARE' ? 'Cesaret 🔥' : 'Doğruluk 💬'}
                </span>
                <span className="text-xs font-semibold text-[#2D2A4F]/70">
                  Oylar: {votedUserIds.length} / {totalVoters} • 🌟 {likesCount}
                </span>
              </div>

              <div className="rounded-2xl bg-[#F4EEFF]/70 p-4 space-y-2">
                <p className="text-xs font-bold text-[#9B7BFF]">{currentPrompt}</p>
                <div className="rounded-xl bg-white border border-[#9B7BFF]/20 p-4">
                  <span className="block text-[11px] font-bold text-[#2D2A4F]/60 mb-1">
                    {activePlayer?.username ?? 'Oyuncu'} yanıtladı:
                  </span>
                  <p className="text-sm font-semibold whitespace-pre-wrap">{currentResponse}</p>
                </div>
              </div>

              {!isMyTurn ? (
                hasVoted ? (
                  <p className="text-center text-xs font-semibold text-emerald-700">
                    Oyun kaydedildi! Diğer oyuncular bekleniyor...
                  </p>
                ) : (
                  <div className="flex flex-wrap items-center justify-center gap-3">
                    <button
                      type="button"
                      onClick={() => onAction('VOTE_AWESOME', { liked: true })}
                      className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-[#FFD97A] hover:brightness-95 text-xs font-extrabold transition shadow-2xs"
                    >
                      <ThumbsUp className="w-4 h-4" />
                      Harika! +15 🌟
                    </button>
                    <button
                      type="button"
                      onClick={() => onAction('VOTE_AWESOME', { liked: false })}
                      className="inline-flex items-center gap-1.5 px-5 py-2.5 rounded-xl bg-[#F4EEFF] hover:bg-[#9B7BFF]/20 text-xs font-bold transition"
                    >
                      Devam Et
                      <ArrowRight className="w-4 h-4" />
                    </button>
                  </div>
                )
              ) : (
                <p className="text-center text-xs font-semibold text-[#2D2A4F]/70">
                  Harika iş! Arkadaşların yanıtını değerlendiriyor...
                </p>
              )}

              {(isMyTurn || isHost) && (
                <div className="flex justify-center pt-1">
                  <button
                    type="button"
                    onClick={() => onAction('NEXT_ROUND', {})}
                    className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-[#9B7BFF] text-white text-xs font-bold hover:brightness-105 transition"
                  >
                    Sonraki Tura Geç
                    <ArrowRight className="w-3.5 h-3.5" />
                  </button>
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {/* Önceki Turlar Geçmişi */}
      {history.length > 0 && (
        <div className="space-y-2">
          <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/70">
            <History className="w-4 h-4 text-[#9B7BFF]" />
            <span>Önceki Turlar</span>
          </div>
          <div className="space-y-2 max-h-56 overflow-y-auto pr-1">
            {history.map((item, idx) => {
              const p = players.find((pl) => pl.userId === item.userId);
              return (
                <div
                  key={`${item.round}-${idx}`}
                  className="rounded-2xl bg-[#F4EEFF]/55 border border-[#9B7BFF]/15 p-3 text-xs space-y-1"
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-bold text-[#9B7BFF]">
                      Tur {item.round} • {p?.username ?? 'Oyuncu'}
                    </span>
                    <span className="px-2 py-0.5 rounded-full bg-white text-[10px] font-bold">
                      {item.skipped
                        ? 'Pas Geçildi'
                        : item.mode === 'DARE'
                          ? `Cesaret 🔥 • 🌟 ${item.likes}`
                          : `Doğruluk 💬 • 🌟 ${item.likes}`}
                    </span>
                  </div>
                  {item.prompt && (
                    <p className="text-[#2D2A4F]/70 italic">{item.prompt}</p>
                  )}
                  {!item.skipped && item.response && (
                    <p className="font-medium text-[#2D2A4F]">{item.response}</p>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}
