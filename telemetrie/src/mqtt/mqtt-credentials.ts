import { ConfigService } from '@nestjs/config';

// identifiants communs aux trois connexions du ms au broker
export function mqttCredentials(config: ConfigService): { username?: string; password?: string } {
  return {
    username: config.get<string>('mqtt.username'),
    password: config.get<string>('mqtt.password'),
  };
}
