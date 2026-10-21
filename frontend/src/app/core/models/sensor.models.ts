export type SensorSubject = {
  type: 'enclosure' | 'animal';
  id: string;
};

export type SensorView = {
  deviceId: string;
  quantity: string;
  subject: SensorSubject;
};