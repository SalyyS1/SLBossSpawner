package dev.salyvn.slBossSpawner.gui;

import dev.salyvn.slBossSpawner.statistics.PeriodType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * Custom InventoryHolder carrying GUI view state and slot-to-boss mappings.
 */
public class BossGuiHolder implements InventoryHolder {
    public enum GuiType {
        BOSS_LIST,
        LEADERBOARD,
        ADMIN_PANEL
    }

    private final GuiType type;
    private final int page;
    private final String metric;
    private final PeriodType period;
    private final Map<Integer, String> slotBossIds = new HashMap<>();
    private Inventory inventory;

    public BossGuiHolder(GuiType type, int page, String metric, PeriodType period) {
        this.type = type;
        this.page = Math.max(0, page);
        this.metric = metric == null ? "damage" : metric;
        this.period = period == null ? PeriodType.ALL_TIME : period;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public GuiType getType() {
        return type;
    }

    public int getPage() {
        return page;
    }

    public String getMetric() {
        return metric;
    }

    public PeriodType getPeriod() {
        return period;
    }

    public void bindBossSlot(int slot, String bossId) {
        slotBossIds.put(slot, bossId);
    }

    public String getBossAtSlot(int slot) {
        return slotBossIds.get(slot);
    }
}
