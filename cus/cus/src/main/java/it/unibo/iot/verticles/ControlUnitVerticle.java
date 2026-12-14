package it.unibo.iot.verticles;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import it.unibo.iot.Configuration;
import it.unibo.iot.model.Enums.*;

public class ControlUnitVerticle extends AbstractVerticle {
    
    private State currentState = State.AUTOMATIC;
    private AlertLevel currentAlert = AlertLevel.NORMAL;
    private int valveOpening = 0;
    private long startTimerL1 = 0;
    private boolean serialReady = false;
    
    @Override
    public void start(Promise<Void> startPromise) {
        log("Starting Control Unit...");
        
        setupEventBusConsumers();
        
        log("Control Unit ready, waiting for Serial...");
        startPromise.complete();
    }
    
    private void setupEventBusConsumers() {
        vertx.eventBus().consumer("serial.ready", msg -> {
            if (!serialReady) {
                serialReady = true;
                log("Serial ready, initializing system state...");
                initializeSystemState();
            }
        });
        
        vertx.eventBus().consumer(Configuration.EB_SERIAL_INCOMING, msg -> {
            handleArduinoMessage(msg.body().toString());
        });
        
        vertx.eventBus().consumer(Configuration.EB_MQTT_DISTANCE, msg -> {
            double distance = Double.parseDouble(msg.body().toString());
            handleMqttDistance(distance);
        });
        
        vertx.eventBus().consumer(Configuration.EB_MQTT_TIMEOUT, msg -> {
            handleMqttTimeout();
        });
        
        vertx.eventBus().consumer(Configuration.EB_MQTT_RECONNECTED, msg -> {
            handleMqttReconnected();
        });
        
        vertx.eventBus().consumer(Configuration.EB_DASHBOARD_MODE, msg -> {
            handleDashboardModeChange(msg.body().toString());
        });
        
        vertx.eventBus().consumer(Configuration.EB_DASHBOARD_VALVE, msg -> {
            handleDashboardValveChange(msg.body().toString());
        });
    }
    
    private void initializeSystemState() {
        log("Setting initial state: " + currentState);
        sendStateToArduino();
        publishSystemState();
        publishValveUpdate();
        publishAlertUpdate();
    }
    
    private void handleArduinoMessage(String msg) {
        try {
            String[] parts = msg.split(":", 2);
            if (parts.length < 2) {
                error("Invalid message format: " + msg);
                return;
            }
            
            int code = Integer.parseInt(parts[0].trim());
            String valueStr = parts[1].trim();
            
            switch (code) {
                case 0:
                    valveOpening = Integer.parseInt(valueStr);
                    log("Valve update from Arduino: " + valveOpening + "%");
                    publishValveUpdate();
                    break;
                
                case 1:
                    int stateCode = Integer.parseInt(valueStr);
                    State state = State.fromCode(stateCode);
                    log("State change from Arduino: " + state);
                    
                    if (currentState != state) {
                        currentState = state;
                        publishSystemState();
                        if (currentState == State.MANUAL) {
                            startTimerL1 = 0;
                        }
                    }
                    break;
                
                case 3:
                    error("Arduino error: " + valueStr);
                    break;
                
                default:
                    error("Unknown message type: " + code);
            }
        } catch (Exception e) {
            error("Error handling Arduino message: " + e.getMessage());
        }
    }
    
    private void handleMqttDistance(double distance) {
        System.out.print("ESP32 Distance: " + String.format("%.2f", distance) + " cm -> ");
        
        vertx.eventBus().publish(Configuration.EB_SYSTEM_WATER_LEVEL, String.valueOf(distance));
        
        if (currentState == State.AUTOMATIC) {
            applyAutoLogic(distance, System.currentTimeMillis());
        } else if (currentState == State.MANUAL) {
            System.out.println("Manual mode");
        } else {
            System.out.println("Unconnected");
        }
    }
    
    private void handleMqttTimeout() {
        if (currentState != State.UNCONNECTED) {
            log("ESP32 timeout, transitioning to UNCONNECTED");
            
            if (currentState != State.MANUAL) {
                transitionToUnconnected();
            }
        }
    }
    
    private void handleMqttReconnected() {
        if (currentState == State.UNCONNECTED) {
            System.out.println("ESP32 reconnected, transitioning to AUTOMATIC");
            currentState = State.AUTOMATIC;
            publishSystemState();
            sendStateToArduino();
            startTimerL1 = 0;
        }
    }
    
    private void handleDashboardModeChange(String modeStr) {
        State newState = State.valueOf(modeStr);
        
        if (currentState != State.UNCONNECTED && newState != currentState) {
            log("Dashboard mode change: " + newState);
            currentState = newState;
            sendStateToArduino();
            publishSystemState();
            
            if (currentState == State.AUTOMATIC) {
                startTimerL1 = 0;
            }
        }
    }
    
    private void handleDashboardValveChange(String percentStr) {
        if (currentState == State.MANUAL) {
            int newValve = Integer.parseInt(percentStr);
            
            if (newValve != valveOpening) {
                log("Dashboard valve change: " + newValve + "%");
                valveOpening = newValve;
                sendValvePercentToArduino(valveOpening);
                publishValveUpdate();
            }
        }
    }
    
    private void applyAutoLogic(double distance, long now) {
        try {
            AlertLevel newAlert = determineAlertLevel(distance);
            
            if (newAlert == AlertLevel.CRITICAL) {
                handleCriticalLevel();
            } else if (newAlert == AlertLevel.WARNING) {
                handleWarningLevel(now);
            } else {
                handleNormalLevel();
            }
        } catch (Exception e) {
            error("Error in auto logic: " + e.getMessage());
        }
    }
    
    private AlertLevel determineAlertLevel(double distance) {
        if (distance < Configuration.L2_CRITICAL) {
            return AlertLevel.CRITICAL;
        } else if (distance < Configuration.L1_WARNING) {
            return AlertLevel.WARNING;
        } else {
            return AlertLevel.NORMAL;
        }
    }
    
    private void handleCriticalLevel() {
        if (currentAlert != AlertLevel.CRITICAL || valveOpening != 100) {
            System.out.println("Critical level, opening 100%");
            setValveOpening(100, ValveCommand.OPEN);
            currentAlert = AlertLevel.CRITICAL;
            publishAlertUpdate();
        } else {
            System.out.println("Critical, valve at 100%");
        }
        startTimerL1 = 0;
    }
    
    private void handleWarningLevel(long now) {
        if (currentAlert != AlertLevel.WARNING) {
            startTimerL1 = now;
            currentAlert = AlertLevel.WARNING;
            publishAlertUpdate();
            System.out.println("Warning, timer started");
            return;
        }
        
        long elapsed = now - startTimerL1;
        long remaining = Configuration.T1_DELAY_MS - elapsed;
        
        if (elapsed >= Configuration.T1_DELAY_MS) {
            if (valveOpening != 50) {
                System.out.println("Timer expired, opening valve to 50%");
                setValveOpening(50, ValveCommand.HALF_OPEN);
            } else {
                System.out.println("Warning, valve at 50%");
            }
        } else {
            System.out.println("Warning, " + (remaining / 1000) + " seconds remaining");
        }
    }
    
    private void handleNormalLevel() {
        if (currentAlert != AlertLevel.NORMAL || valveOpening > 0) {
            if (valveOpening > 0) {
                System.out.println("Normal level, closing valve");
                setValveOpening(0, ValveCommand.CLOSE);
            } else {
                System.out.println("Back to normal");
            }
            currentAlert = AlertLevel.NORMAL;
            publishAlertUpdate();
            startTimerL1 = 0;
        } else {
            System.out.println("Normal");
        }
    }
    
    private void transitionToUnconnected() {
        currentState = State.UNCONNECTED;
        currentAlert = AlertLevel.NORMAL;
        sendStateToArduino();
        publishSystemState();
        publishAlertUpdate();
        startTimerL1 = 0;
        
        if (valveOpening > 0) {
            System.out.println("Closing valve for safety");
            setValveOpening(0, ValveCommand.CLOSE);
        }
    }
    
    private void setValveOpening(int percent, ValveCommand command) {
        vertx.eventBus().publish(Configuration.EB_SERIAL_SEND_VALVE_CMD, command.toString());
        valveOpening = percent;
        publishValveUpdate();
    }
    
    private void sendStateToArduino() {
        vertx.eventBus().publish(Configuration.EB_SERIAL_SEND_STATE, currentState.toString());
    }
    
    private void sendValvePercentToArduino(int percent) {
        vertx.eventBus().publish(Configuration.EB_SERIAL_SEND_VALVE_PCT, String.valueOf(percent));
    }
    
    private void publishSystemState() {
        vertx.eventBus().publish(Configuration.EB_SYSTEM_STATE, currentState.toString());
    }
    
    private void publishValveUpdate() {
        vertx.eventBus().publish(Configuration.EB_SYSTEM_VALVE, String.valueOf(valveOpening));
    }
    
    private void publishAlertUpdate() {
        vertx.eventBus().publish(Configuration.EB_SYSTEM_ALERT, currentAlert.toString());
    }
    
    private void log(String msg) {
        System.out.println("ControlUnit: " + msg);
    }
    
    private void error(String msg) {
        System.err.println("ControlUnit: " + msg);
    }
}
