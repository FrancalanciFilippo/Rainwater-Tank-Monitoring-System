package it.unibo.iot.model;

public class Enums {
    
    public enum State {
        AUTOMATIC(0),
        MANUAL(1),
        UNCONNECTED(2);
        
        private final int code;
        
        State(int code) {
            this.code = code;
        }
        
        public int getCode() {
            return code;
        }
        
        public static State fromCode(int code) {
            for (State s : State.values()) {
                if (s.code == code) {
                    return s;
                }
            }
            throw new IllegalArgumentException("Unknown state code: " + code);
        }
    }
    
    public enum AlertLevel {
        NORMAL,
        WARNING,
        CRITICAL
    }
    
    public enum ValveCommand {
        OPEN(0),
        CLOSE(1),
        HALF_OPEN(2);
        
        private final int code;
        
        ValveCommand(int code) {
            this.code = code;
        }
        
        public int getCode() {
            return code;
        }
    }
    
    public enum MessageType {
        PERCENT(0),
        SWITCH_STATE(1),
        COMMAND(2),
        ERROR(3);
        
        private final int code;
        
        MessageType(int code) {
            this.code = code;
        }
        
        public int getCode() {
            return code;
        }
    }
}
