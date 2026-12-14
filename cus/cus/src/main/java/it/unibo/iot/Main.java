package it.unibo.iot;

import io.vertx.core.*;
import it.unibo.iot.verticles.*;
import java.util.List;

public class Main {
    
    public static void main(String[] args) {
        System.out.println("CUS Control Unit - Vertx Mode");
        System.out.println("Starting deployment...\n");
        
        final Vertx vertx = Vertx.vertx();
        
        Future.all(
            List.of(
                vertx.deployVerticle(new SerialVerticle(),
                    new DeploymentOptions().setThreadingModel(ThreadingModel.WORKER)),
                vertx.deployVerticle(new MqttVerticle(),
                    new DeploymentOptions().setThreadingModel(ThreadingModel.WORKER)),
                vertx.deployVerticle(new HttpVerticle()),
                vertx.deployVerticle(new ControlUnitVerticle())
            )
        )
        .onSuccess(result -> {
            System.out.println("\nAll verticles deployed successfully");
            System.out.println("Serial: " + Configuration.SERIAL_PORT);
            System.out.println("HTTP: http://localhost:" + Configuration.HTTP_PORT);
            System.out.println("MQTT: " + Configuration.MQTT_TOPIC);
            System.out.println("\nPress ENTER to shutdown\n");
            
            new Thread(() -> {
                try {
                    System.in.read();
                    System.out.println("\nShutting down...");
                    vertx.close().onComplete(v -> {
                        System.out.println("Shutdown complete");
                        System.exit(0);
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
        })
        .onFailure(err -> {
            System.err.println("Deployment failed: " + err.getMessage());
            err.printStackTrace();
            vertx.close();
        });
    }
}
