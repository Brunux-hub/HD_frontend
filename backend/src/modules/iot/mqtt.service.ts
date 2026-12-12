import { Injectable, Logger, OnModuleDestroy, OnModuleInit } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { connect, MqttClient } from 'mqtt';

/**
 * Publica avisos al ESP32 (simulado en Wokwi) a través de un broker MQTT.
 * El ESP32 está suscrito a MQTT_TOPIC y hace sonar el buzzer al recibir "CITA".
 *
 * Nunca lanza errores hacia quien lo llama: si el broker no está disponible,
 * la cita se crea igual y solo queda un aviso en el log.
 */
@Injectable()
export class MqttService implements OnModuleInit, OnModuleDestroy {
  private readonly logger = new Logger(MqttService.name);
  private client: MqttClient | null = null;
  private readonly enabled: boolean;
  private readonly url: string;
  private readonly topic: string;

  constructor(config: ConfigService) {
    this.enabled = config.get<string>('MQTT_ENABLED', 'false') === 'true';
    this.url = config.get<string>('MQTT_URL', 'mqtt://broker.hivemq.com:1883');
    this.topic = config.get<string>('MQTT_TOPIC', '');
  }

  onModuleInit() {
    if (!this.enabled) {
      this.logger.log('MQTT deshabilitado (MQTT_ENABLED != true).');
      return;
    }
    if (!this.topic) {
      this.logger.warn('MQTT_TOPIC vacío: no se enviarán avisos al ESP32.');
      return;
    }

    const clientId = `healthypets-backend-${Math.random().toString(16).slice(2, 10)}`;
    this.client = connect(this.url, {
      clientId,
      clean: true,
      reconnectPeriod: 5000,
      connectTimeout: 10000,
    });

    this.client.on('connect', () =>
      this.logger.log(`Conectado a ${this.url} (tópico ${this.topic}).`),
    );
    this.client.on('reconnect', () => this.logger.warn('Reconectando al broker MQTT...'));
    this.client.on('error', (err) => this.logger.warn(`Error MQTT: ${err.message}`));
  }

  async onModuleDestroy() {
    await this.client?.endAsync().catch(() => undefined);
  }

  /** Avisa al ESP32 que se creó una cita. Fire-and-forget. */
  notifyNewAppointment(appointmentId?: number) {
    if (!this.client) return;
    if (!this.client.connected) {
      this.logger.warn('Broker MQTT no conectado: aviso de cita omitido.');
      return;
    }
    // QoS 1: el broker guarda el aviso para la sesión persistente del ESP32 si
    // está reconectando. Sin retain: con retain sonaría en cada reconexión.
    this.client.publish(this.topic, 'CITA', { qos: 1, retain: false }, (err) => {
      if (err) {
        this.logger.warn(`No se pudo publicar el aviso de cita: ${err.message}`);
      } else {
        this.logger.log(`Aviso "CITA" publicado${appointmentId ? ` (cita #${appointmentId})` : ''}.`);
      }
    });
  }
}
