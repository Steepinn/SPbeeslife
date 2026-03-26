package ru.spbeeslife.gui;

import org.bukkit.Location;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import ru.spbeeslife.SPBeeslifePlugin;

public final class HoneyGatherHolder implements InventoryHolder {

    public enum Mode {
        BOTTLE,
        SHEARS
    }

    public enum ActiveEvent {
        NONE,
        CALM,
        ANGRY,
        BURST
    }

    private final SPBeeslifePlugin plugin;
    private Inventory inventory;
    private final Location hiveLocation;
    private final Mode mode;
    private final EquipmentSlot hand;
    private final int expectedTokens;
    private final double rewardMultiplier;
    private final double qualityMultiplier;
    private final ActiveEvent activeEvent;
    private volatile boolean completed;
    private volatile boolean quietFailClose;
    private volatile boolean abortedByDecoy;

    public HoneyGatherHolder(
            SPBeeslifePlugin plugin,
            Location hiveLocation,
            Mode mode,
            EquipmentSlot hand,
            int expectedTokens,
            double rewardMultiplier,
            double qualityMultiplier,
            ActiveEvent activeEvent) {
        this.plugin = plugin;
        this.hiveLocation = hiveLocation.clone();
        this.mode = mode;
        this.hand = hand;
        this.expectedTokens = expectedTokens;
        this.rewardMultiplier = rewardMultiplier;
        this.qualityMultiplier = qualityMultiplier;
        this.activeEvent = activeEvent;
    }

    public void linkInventory(Inventory inv) {
        this.inventory = inv;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public SPBeeslifePlugin plugin() { return plugin; }
    public Location hiveLocation() { return hiveLocation; }
    public Mode mode() { return mode; }
    public EquipmentSlot hand() { return hand; }
    public int expectedTokens() { return expectedTokens; }
    public double rewardMultiplier() { return rewardMultiplier; }
    public double qualityMultiplier() { return qualityMultiplier; }
    public ActiveEvent activeEvent() { return activeEvent; }

    public boolean completed() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public boolean quietFailClose() { return quietFailClose; }
    public void setQuietFailClose(boolean quietFailClose) { this.quietFailClose = quietFailClose; }

    public boolean abortedByDecoy() { return abortedByDecoy; }
    public void setAbortedByDecoy(boolean abortedByDecoy) { this.abortedByDecoy = abortedByDecoy; }
}
