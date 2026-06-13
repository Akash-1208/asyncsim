import { Client } from '@stomp/stompjs';
import { useEffect } from 'react';

export function useRunsSocket(onEvent) {
  useEffect(() => {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const client = new Client({
      brokerURL: `${protocol}//${window.location.host}/ws`,
      reconnectDelay: 3000,
      onConnect: () => {
        client.subscribe('/topic/runs', (message) => {
          onEvent(JSON.parse(message.body));
        });
      }
    });

    client.activate();
    return () => client.deactivate();
  }, [onEvent]);
}
