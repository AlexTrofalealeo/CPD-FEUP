package Week7;

import java.util.*;

public class Sensor {
    private int id;
    private List<Float> values;
    
    public Sensor(int id) {
        this.id = id;
        this.values = new ArrayList<>();
    }
    
    public void addValue(float value) {
        values.add(value);
    }
    
    public float getAverage() {
        if (values.isEmpty()) return 0;
        float sum = 0;
        for (float v : values) {
            sum += v;
        }
        return sum / values.size();
    }
}
