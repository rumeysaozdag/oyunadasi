import { Client, type IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import type { RoomInviteNotification } from '../types/game';

const WS_URL = import.meta.env.VITE_WS_URL ?? '/ws';

export class NotificationSocketClient {
  private client: Client | null = null;
  private activeToken: string | null = null;

  connect(params: {
    token: string;
    onNotification: (notification: RoomInviteNotification) => void;
  }) {
    const { token, onNotification } = params;
    if (this.client && this.activeToken === token) {
      return;
    }

    this.disconnect();
    this.activeToken = token;

    const client = new Client({
      webSocketFactory: () => new SockJS(WS_URL),
      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },
      reconnectDelay: 3500,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        client.subscribe('/user/queue/notifications', (frame: IMessage) => {
          try {
            const payload = JSON.parse(frame.body) as RoomInviteNotification;
            if (payload && typeof payload === 'object') {
              onNotification(payload);
            }
          } catch {
            // Geçersiz bildirim çerçevesi yoksayılır
          }
        });
      },
    });

    this.client = client;
    client.activate();
  }

  disconnect() {
    if (this.client) {
      const current = this.client;
      this.client = null;
      this.activeToken = null;
      void current.deactivate();
    }
  }
}

export const notificationSocket = new NotificationSocketClient();
