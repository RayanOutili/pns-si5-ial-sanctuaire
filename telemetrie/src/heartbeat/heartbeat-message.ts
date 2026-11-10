export const HEARTBEAT_TOPIC = 'evenements/telemetrie/vie';
export const SERVICE_NAME = 'telemetry';

// message au format de contrats/telemetrie-vie.schema.json
export function heartbeatMessage(now: Date) {
  return {
    service: SERVICE_NAME,
    sentAt: now.toISOString(),
  };
}
