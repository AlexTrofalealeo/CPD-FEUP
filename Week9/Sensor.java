package Week9;

import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class Sensor {
    private int id;
    private List<Float> values;
    private final ReentrantLock lock;
    
    public Sensor(int id) {
        this.id = id;
        this.values = new ArrayList<>();
        this.lock = new ReentrantLock();
    }
    
    public void addValue(float value) {
        lock.lock();
        try {
            values.add(value);
        } finally {
            lock.unlock();
        }
    }
    
    public float getAverage() {
        lock.lock();
        try {
            if (values.isEmpty()) return 0;
            float sum = 0;
            for (float v : values) {
                sum += v;
            }
            return sum / values.size();
        } finally {
            lock.unlock();
        }
    }
}
