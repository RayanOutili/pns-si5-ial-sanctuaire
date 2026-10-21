export type AlertStatus = 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED';
export type AlertKind = 'OUT_OF_NORMAL_RANGE' | 'ON_SITE_CHECK';

export type AlertSubject = {
  type: string;
  id: string;
};

export type AlertView = {
  id: string;
  subject: AlertSubject;
  quantity: string;
  kind: AlertKind;
  value: number;
  unit: string;
  reason: string;
  status: AlertStatus;
  raisedAt: string;
  acknowledgedBy: string | null;
  acknowledgedAt: string | null;
  resolvedAt: string | null;
  resolvedBy: string | null;
};