export type MonitoringRange = {
  min: number;
  max: number;
  tolerance: number;
  minDurationSeconds: number;
};

export type MonitoringProfile = {
  type: string;
  id: string;
  ranges: Record<string, MonitoringRange>;
};