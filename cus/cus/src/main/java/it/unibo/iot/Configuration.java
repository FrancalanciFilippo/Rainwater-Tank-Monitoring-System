package it.unibo.iot;

public class Configuration {
    
    //Serial Configuration
    public static final String SERIAL_PORT = "COM4";
    public static final int SERIAL_RATE = 9600;
    public static final int SERIAL_WAIT_MS = 4000;
    
    //HTTP Configuration
    public static final int HTTP_PORT = 8080;
    public static final int MAX_HISTORY = 50;
    
    //MQTT Configuration
    public static final String MQTT_BROKER = "tcp://test.mosquitto.org:1883";
    public static final String MQTT_TOPIC = "ESP32-SONAR-DISTANCE";
    public static final long MQTT_TIMEOUT_MS = 10000;
    
    //Water Level Thresholds
    public static final double L1_WARNING = 15.0;
    public static final double L2_CRITICAL = 5.0;
    public static final long T1_DELAY_MS = 5000;
    
    //Event Bus Addresses
    public static final String EB_SERIAL_READY = "serial.ready";
    public static final String EB_SERIAL_INCOMING = "serial.incoming";
    public static final String EB_SERIAL_SEND_STATE = "serial.send.state";
    public static final String EB_SERIAL_SEND_VALVE_CMD = "serial.send.valve.command";
    public static final String EB_SERIAL_SEND_VALVE_PCT = "serial.send.valve.percent";
    
    public static final String EB_MQTT_DISTANCE = "mqtt.distance";
    public static final String EB_MQTT_TIMEOUT = "mqtt.timeout";
    public static final String EB_MQTT_RECONNECTED = "mqtt.reconnected";
    
    public static final String EB_DASHBOARD_MODE = "dashboard.mode.change";
    public static final String EB_DASHBOARD_VALVE = "dashboard.valve.change";
    
    public static final String EB_SYSTEM_STATE = "system.state.update";
    public static final String EB_SYSTEM_VALVE = "system.valve.update";
    public static final String EB_SYSTEM_ALERT = "system.alert.update";
    public static final String EB_SYSTEM_WATER_LEVEL = "system.water.level";
}
