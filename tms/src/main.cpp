#include <WiFi.h>
#include <PubSubClient.h>
#include "Components/Led.h"
#include "Components/Sonar.h"

#define SSID_NAME "SKYWIFI_IVSE9"
#define SSID_PASS "8HfZrTs717sN"
#define MQTT_SERVER "test.mosquitto.org"
#define MQTT_PORT 1883
#define TOPIC_NAME "ESP32-SONAR-DISTANCE"

#define TRIG_PIN 14
#define ECHO_PIN 13
#define GREEN_LED_PIN 32
#define RED_LED_PIN 33

Led greenLed(GREEN_LED_PIN);
Led redLed(RED_LED_PIN);
Sonar sonar(TRIG_PIN, ECHO_PIN);

WiFiClient espClient;
PubSubClient client(espClient);

TaskHandle_t NetworkTaskHandle;
TaskHandle_t SensorTaskHandle;

volatile bool isMqttConnected = false;

void TaskNetwork(void *pvParameters) {
    greenLed.init();
    redLed.init();
    redLed.on();
    greenLed.off();
    
    WiFi.mode(WIFI_STA);
    WiFi.begin(SSID_NAME, SSID_PASS);
    
    while (WiFi.status() != WL_CONNECTED) {
        delay(500);
    }
    
    client.setServer(MQTT_SERVER, MQTT_PORT);
    
    for (;;) {
        if (WiFi.status() == WL_CONNECTED) {
            if (!client.connected()) {
                isMqttConnected = false;
                redLed.on();
                greenLed.off();
                
                String clientId = "ESP32-" + String(random(0xffff), HEX);
                
                if (client.connect(clientId.c_str())) {
                    isMqttConnected = true;
                    redLed.off();
                    greenLed.on();
                }
            } else {
                isMqttConnected = true;
                redLed.off();
                greenLed.on();
                client.loop();
            }
        } else {
            isMqttConnected = false;
            redLed.on();
            greenLed.off();
        }
        
        vTaskDelay(100);
    }
}

void TaskSensor(void *pvParameters) {
    sonar.init();
    
    for (;;) {
        long distance = sonar.GetDistance();
        
        if (isMqttConnected) {
            String msg = String(distance);
            client.publish(TOPIC_NAME, msg.c_str());
        }
        
        vTaskDelay(2000);
    }
}

void setup() {
    Serial.begin(115200);
    
    xTaskCreatePinnedToCore(TaskNetwork, "NetworkTask", 8192, NULL, 2, &NetworkTaskHandle, 0);
    xTaskCreatePinnedToCore(TaskSensor, "SensorTask", 4096, NULL, 1, &SensorTaskHandle, 1);
}

void loop() {
    vTaskDelay(1000);
}
