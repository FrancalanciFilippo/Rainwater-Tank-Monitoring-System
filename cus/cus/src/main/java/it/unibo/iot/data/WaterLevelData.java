package it.unibo.iot.data;

public class WaterLevelData {
    private double level;
    private long time;
    
    public WaterLevelData(double level, long time) {
        this.level = level;
        this.time = time;
    }
    
    public double getLevel() {
        return level;
    }
    
    public long getTime() {
        return time;
    }
}
