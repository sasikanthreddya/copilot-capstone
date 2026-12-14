import { useState } from 'react';

export type NotificationKind = 'success' | 'info' | 'error';

export interface NotificationMessage {
  id: number;
  kind: NotificationKind;
  text: string;
}

let nextId = 1;

export function useNotifications() {
  const [notifications, setNotifications] = useState<NotificationMessage[]>([]);

  function notify(kind: NotificationKind, text: string) {
    const id = nextId++;
    setNotifications((current) => [...current, { id, kind, text }]);
    setTimeout(() => {
      setNotifications((current) => current.filter((n) => n.id !== id));
    }, 3000);
  }

  return { notifications, notify };
}

export function Notifications({ notifications }: { notifications: NotificationMessage[] }) {
  return (
    <div role="status" aria-live="polite" className="notifications">
      {notifications.map((n) => (
        <div key={n.id} className={`notification notification--${n.kind}`}>
          {n.text}
        </div>
      ))}
    </div>
  );
}
