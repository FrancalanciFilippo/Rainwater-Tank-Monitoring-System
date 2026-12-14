package it.unibo.iot.verticles;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import org.eclipse.paho.client.mqttv3.*;
import it.unibo.iot.Configuration;

public class MqttVerticle extends AbstractVerticle {

    private MqttClient client;
    private long lastMessageTime = 0;
    private long timeoutCheckerId;

    @Override
    public void start(Promise<Void> startPromise) {
        String clientId = "cus-control-unit-" + System.currentTimeMillis();

        try {
            log("Connecting to broker: " + Configuration.MQTT_BROKER);
            client = new MqttClient(Configuration.MQTT_BROKER, clientId);
            client.setCallback(createCallback());
            client.connect();
            log("Connected successfully");

            client.subscribe(Configuration.MQTT_TOPIC, 1);
            log("Subscribed to topic: " + Configuration.MQTT_TOPIC);

            lastMessageTime = System.currentTimeMillis();
            startTimeoutChecker();

            startPromise.complete();

        } catch (Exception e) {
            startPromise.fail(e);
        }
    }

    private MqttCallback createCallback() {
        return new MqttCallback() {
            @Override
            public void connectionLost(Throwable cause) {
                error("Connection lost: " + cause.getMessage());
                vertx.eventBus().publish(Configuration.EB_MQTT_TIMEOUT, "DISCONNECTED");
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) {
                try {
                    String data = new String(message.getPayload());
                    double distance = Double.parseDouble(data.trim());
                    boolean wasInTimeout = (lastMessageTime == 0);
                    lastMessageTime = System.currentTimeMillis();
                    if (wasInTimeout) {
                        log("Reconnected! Received first message after timeout");
                        vertx.eventBus().publish(Configuration.EB_MQTT_RECONNECTED, "");
                    }

                    vertx.eventBus().publish(Configuration.EB_MQTT_DISTANCE, String.valueOf(distance));

                } catch (NumberFormatException e) {
                    error("Invalid sensor data: " + new String(message.getPayload()));
                } catch (Exception e) {
                    error("Error processing message: " + e.getMessage());
                }
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
            }
        };
    }

    private void startTimeoutChecker() {
        timeoutCheckerId = vertx.setPeriodic(1000, id -> {
            long now = System.currentTimeMillis();
            long timeSinceLastMessage = now - lastMessageTime;

            if (lastMessageTime > 0 && timeSinceLastMessage > Configuration.MQTT_TIMEOUT_MS) {
                log("Timeout detected: " + (timeSinceLastMessage / 1000) + " seconds");
                vertx.eventBus().publish(Configuration.EB_MQTT_TIMEOUT, "TIMEOUT");
                lastMessageTime = 0;
            }
        });
    }

    @Override
    public void stop(Promise<Void> stopPromise) {
        try {
            if (timeoutCheckerId > 0) {
                vertx.cancelTimer(timeoutCheckerId);
            }

            if (client != null && client.isConnected()) {
                log("Disconnecting...");
                client.disconnect(3000);
                client.close();
                log("Disconnected");
            }
            stopPromise.complete();
        } catch (Exception e) {
            stopPromise.fail(e);
        }
    }

    private void log(String msg) {
        System.out.println("MQTT: " + msg);
    }

    private void error(String msg) {
        System.err.println("MQTT: " + msg);
    }
}
