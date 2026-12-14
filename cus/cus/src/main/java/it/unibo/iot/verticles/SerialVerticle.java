package it.unibo.iot.verticles;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import jssc.*;
import java.util.concurrent.*;
import it.unibo.iot.Configuration;
import it.unibo.iot.model.Enums.*;

public class SerialVerticle extends AbstractVerticle implements SerialPortEventListener {
    
    private SerialPort serialPort;
    private BlockingQueue<String> queue;
    private StringBuffer currentMsg = new StringBuffer("");
    private boolean initialized = false;
    
    @Override
    public void start(Promise<Void> startPromise) {
        queue = new ArrayBlockingQueue<>(100);
        
        try {
            log("Opening port " + Configuration.SERIAL_PORT + "...");
            serialPort = new SerialPort(Configuration.SERIAL_PORT);
            serialPort.openPort();
            serialPort.setParams(
                Configuration.SERIAL_RATE,
                SerialPort.DATABITS_8,
                SerialPort.STOPBITS_1,
                SerialPort.PARITY_NONE
            );
            serialPort.setFlowControlMode(SerialPort.FLOWCONTROL_NONE);
            serialPort.addEventListener(this);
            
            log("Port opened successfully");
            log("Waiting Arduino reset (" + (Configuration.SERIAL_WAIT_MS/1000) + " seconds)...");
            
            vertx.setTimer(Configuration.SERIAL_WAIT_MS, id -> {
                if (!initialized) {
                    initialized = true;
                    log("Arduino ready");
                    setupEventBusConsumers();
                    startMessageProcessor();
                    
                    vertx.eventBus().publish("serial.ready", "");
                    startPromise.complete();
                }
            });
            
        } catch (Exception e) {
            startPromise.fail(e);
        }
    }
    
    private void setupEventBusConsumers() {
        vertx.eventBus().consumer(Configuration.EB_SERIAL_SEND_STATE, msg -> {
            sendState(State.valueOf(msg.body().toString()));
        });
        
        vertx.eventBus().consumer(Configuration.EB_SERIAL_SEND_VALVE_CMD, msg -> {
            sendValveCommand(ValveCommand.valueOf(msg.body().toString()));
        });
        
        vertx.eventBus().consumer(Configuration.EB_SERIAL_SEND_VALVE_PCT, msg -> {
            sendValvePercent(Integer.parseInt(msg.body().toString()));
        });
    }
    
    private void startMessageProcessor() {
        vertx.setPeriodic(100, id -> {
            if (!queue.isEmpty()) {
                try {
                    String msg = queue.poll();
                    if (msg != null) {
                        log("Received: " + msg);
                        vertx.eventBus().publish(Configuration.EB_SERIAL_INCOMING, msg);
                    }
                } catch (Exception e) {
                    error("Message processing error: " + e.getMessage());
                }
            }
        });
    }
    
    @Override
    public void serialEvent(SerialPortEvent event) {
        if (event.isRXCHAR() && event.getEventValue() > 0) {
            try {
                String data = serialPort.readString(event.getEventValue());
                data = data.replaceAll("\r", "");
                currentMsg.append(data);
                
                boolean goAhead = true;
                while (goAhead) {
                    String buffer = currentMsg.toString();
                    int index = buffer.indexOf("\n");
                    if (index >= 0) {
                        String completeMsg = buffer.substring(0, index);
                        queue.put(completeMsg);
                        currentMsg = new StringBuffer("");
                        if (index + 1 < buffer.length()) {
                            currentMsg.append(buffer.substring(index + 1));
                        }
                    } else {
                        goAhead = false;
                    }
                }
            } catch (Exception ex) {
                error("Serial event error: " + ex.getMessage());
            }
        }
    }
    
    private void sendState(State state) {
        try {
            String message = MessageType.SWITCH_STATE.getCode() + ":" + state.getCode() + "\n";
            serialPort.writeString(message);
            log("Sent: " + message.trim());
        } catch (Exception e) {
            error("Error sending state: " + e.getMessage());
        }
    }
    
    private void sendValveCommand(ValveCommand command) {
        try {
            String message = MessageType.COMMAND.getCode() + ":" + command.getCode() + "\n";
            serialPort.writeString(message);
            log("Sent: " + message.trim());
        } catch (Exception e) {
            error("Error sending command: " + e.getMessage());
        }
    }
    
    private void sendValvePercent(int percent) {
        try {
            String message = MessageType.PERCENT.getCode() + ":" + percent + "\n";
            serialPort.writeString(message);
            log("Sent: " + message.trim());
        } catch (Exception e) {
            error("Error sending percent: " + e.getMessage());
        }
    }
    
    @Override
    public void stop(Promise<Void> stopPromise) {
        try {
            log("Closing port...");
            if (serialPort != null) {
                serialPort.removeEventListener();
                serialPort.closePort();
            }
            log("Port closed");
            stopPromise.complete();
        } catch (Exception ex) {
            stopPromise.fail(ex);
        }
    }
    
    private void log(String msg) {
        System.out.println("Serial: " + msg);
    }
    
    private void error(String msg) {
        System.err.println("Serial: " + msg);
    }
}
