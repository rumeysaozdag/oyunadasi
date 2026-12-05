import { Client, type IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import type { GameSessionView, RoomEvent, WsConnectionStatus } from '../types/game';

const WS_URL = import.meta.env.VITE_WS_URL ?? '/ws';

export class RoomSocketClient {
  private client: Client | null = null;
  private activeRoomCode: string | null = null;

  connect(params: {
    token: string;
    roomCode: string;
    onStatusChange: (status: WsConnectionStatus) => void;
    onEvent: (event: RoomEvent) => void;
    onPrivateGameView: (view: GameSessionView) => void;
  }) {
    this.disconnect();

    const { token, roomCode, onStatusChange, onEvent, onPrivateGameView } = params;
    this.activeRoomCode = roomCode;
    let hasConnectedOnce = false;

    onStatusChange('connecting');

    const client = new Client({
      webSocketFactory: () => new SockJS(WS_URL),
      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },
      reconnectDelay: 2500,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        hasConnectedOnce = true;
        onStatusChange('connected');

        client.subscribe(`/topic/rooms/${roomCode}`, (frame: IMessage) => {
          try {
            const event = JSON.parse(frame.body) as RoomEvent;
            onEvent(event);
          } catch {
            // Geçersiz çerçeve yoksayılır
          }
        });

        client.subscribe(`/user/queue/game/${roomCode}`, (frame: IMessage) => {
          try {
            const view = JSON.parse(frame.body) as GameSessionView;
            onPrivateGameView(view);
          } catch {
            // Geçersiz çerçeve yoksayılır
          }
        });

        client.publish({
          destination: `/app/rooms/${roomCode}/sync`,
          body: '{}',
        });
      },
      onWebSocketClose: () => {
        if (this.client === client) {
          onStatusChange(hasConnectedOnce ? 'reconnecting' : 'disconnected');
        }
      },
      onStompError: () => {
        onStatusChange('reconnecting');
      },
    });

    this.client = client;
    client.activate();
  }

  sendChat(text: string) {
    if (!this.client?.connected || !this.activeRoomCode) return;
    this.client.publish({
      destination: `/app/rooms/${this.activeRoomCode}/chat`,
      body: JSON.stringify({ text }),
    });
  }

  sendGameAction(actionType: string, payload: Record<string, unknown> = {}) {
    if (!this.client?.connected || !this.activeRoomCode) return;
    this.client.publish({
      destination: `/app/games/${this.activeRoomCode}/action`,
      body: JSON.stringify({ actionType, payload }),
    });
  }

  disconnect() {
    if (this.client) {
      const current = this.client;
      this.client = null;
      this.activeRoomCode = null;
      void current.deactivate();
    }
  }
}

export const roomSocket = new RoomSocketClient();
