// Healthy Pets IoT - ESP32 + buzzer (Wokwi)
// Proyecto: https://wokwi.com/projects/478160948922175489
// Suena el buzzer cuando el backend publica "CITA" al crear una cita.
// MQTT_TOPIC debe coincidir con MQTT_TOPIC del backend (docker-compose.yml).

#include <WiFi.h>
#include <PubSubClient.h>

const int BUZZER_PIN = 25;

const char* WIFI_SSID = "Wokwi-GUEST";
const char* WIFI_PASSWORD = "";

const char* MQTT_SERVER = "broker.hivemq.com";
const int MQTT_PORT = 1883;

// Tópico propio y poco adivinable (el broker es público).
const char* MQTT_TOPIC = "healthypets/alarma/ad0b02cbc9c62066";

WiFiClient espClient;
PubSubClient client(espClient);
String clientId;

void sonarAlarma() {
  Serial.println(">>> ACTIVANDO BUZZER <<<");

  for (int i = 0; i < 3; i++) {
    Serial.println("Pitido");
    tone(BUZZER_PIN, 2000);
    delay(500);
    noTone(BUZZER_PIN);
    delay(300);
  }

  Serial.println(">>> ALARMA FINALIZADA <<<");
}

void callback(char* topic, byte* payload, unsigned int length) {
  String mensaje = "";

  for (unsigned int i = 0; i < length; i++) {
    mensaje += (char)payload[i];
  }

  mensaje.trim();

  Serial.print("Mensaje recibido: [");
  Serial.print(mensaje);
  Serial.println("]");

  if (mensaje.equalsIgnoreCase("CITA")) {
    sonarAlarma();
  }
}

void conectarMQTT() {
  while (!client.connected()) {
    Serial.print("Conectando a MQTT como ");
    Serial.print(clientId);
    Serial.print("...");

    // cleanSession=false: si la conexión se corta, el broker guarda los avisos
    // QoS 1 y los entrega al reconectar con el mismo clientId.
    if (client.connect(clientId.c_str(), NULL, NULL, 0, 0, false, 0, false)) {
      Serial.println(" conectado.");

      client.subscribe(MQTT_TOPIC, 1);
      Serial.print("Suscripcion activa: ");
      Serial.println(MQTT_TOPIC);
      Serial.println("Esperando citas...");
    } else {
      Serial.print(" Error: ");
      Serial.println(client.state());
      delay(3000);
    }
  }
}

void setup() {
  Serial.begin(115200);
  pinMode(BUZZER_PIN, OUTPUT);
  noTone(BUZZER_PIN);

  Serial.println("=== Healthy Pets IoT ===");
  Serial.println("Conectando a Wi-Fi...");

  WiFi.begin(WIFI_SSID, WIFI_PASSWORD, 6);

  while (WiFi.status() != WL_CONNECTED) {
    delay(300);
    Serial.print(".");
  }

  Serial.println("\nWi-Fi conectado.");

  // ID MQTT único por ejecución. En Wokwi todas las simulaciones comparten la
  // misma MAC y el emulador es determinista (randomSeed(micros()) antes del
  // Wi-Fi da siempre el mismo valor). micros() tras conectar depende de la red
  // real, así que varía; si dos clientes usan el mismo ID el broker los expulsa.
  uint32_t sufijo = esp_random() ^ micros();
  clientId = "HealthyPets-" + String(sufijo, HEX);

  client.setServer(MQTT_SERVER, MQTT_PORT);
  client.setCallback(callback);
  // Keepalive al máximo: Wokwi suele correr muy por debajo del tiempo real y el
  // ping (medido en tiempo simulado) llegaría tarde; con 30 s el broker cortaba
  // la conexión cada ~45 s reales y se perdían avisos. (0 no sirve: PubSubClient
  // lo interpreta como "ping en cada loop" y se desconecta solo.)
  client.setKeepAlive(65535);
}

void loop() {
  if (WiFi.status() != WL_CONNECTED) {
    WiFi.reconnect();
    delay(500);
    return;
  }

  if (!client.connected()) {
    conectarMQTT();
  }

  client.loop();
}
