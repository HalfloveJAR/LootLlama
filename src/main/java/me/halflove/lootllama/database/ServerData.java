package me.halflove.lootllama.database;

import com.j256.ormlite.field.DatabaseField;

public class ServerData {

    public static final int DEFAULT_ID = 1;

    @DatabaseField(id = true)
    private int id = DEFAULT_ID;
    @DatabaseField(canBeNull = false, defaultValue = "0")
    private double moneyInPool;
    @DatabaseField(canBeNull = false, defaultValue = "0")
    private int totalLlamaCompletions;

    public ServerData() {
    }

    public double getMoneyInPool() {
        return moneyInPool;
    }

    public void setMoneyInPool(double moneyInPool) {
        this.moneyInPool = moneyInPool;
    }

    public int getTotalLlamaCompletions() {
        return totalLlamaCompletions;
    }

    public void setTotalLlamaCompletions(int totalLlamaCompletions) {
        this.totalLlamaCompletions = totalLlamaCompletions;
    }
}

