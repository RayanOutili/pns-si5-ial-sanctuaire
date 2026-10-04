import { Logger } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { NestFactory } from '@nestjs/core';
import { AppModule } from './app.module';

async function bootstrap() {
  const app = await NestFactory.create(AppModule);
  // Ferme proprement les connexions (MQTT, base) quand le conteneur s'arrête
  app.enableShutdownHooks();

  const port = app.get(ConfigService).get<number>('port', 3000);
  await app.listen(port);
  Logger.log(`Ms télémétrie démarré sur le port ${port}`, 'Bootstrap');
}

bootstrap();
