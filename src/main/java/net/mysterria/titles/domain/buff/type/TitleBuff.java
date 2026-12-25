package net.mysterria.titles.domain.buff.type;

import net.mysterria.titles.MysterriaTitles;
import net.mysterria.titles.domain.buff.service.TitleBonusService;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

public abstract class TitleBuff {

    protected final MysterriaTitles plugin;
    protected final TitleBonusService bonusService;

    protected TitleBuff(MysterriaTitles plugin) {
        this.plugin = plugin;
        this.bonusService = plugin.getBonusService();
    }

    public abstract String id();

    public abstract void register();

    public abstract void unregister();

    protected double multiplierFor(UUID uuid) {
        return bonusService.getMultiplier(uuid, id());
    }

    // Most amounts are 1 to 7: plain rounding would drop a small bonus on every one of them
    protected static int roll(double amount) {
        return (int) (amount + ThreadLocalRandom.current().nextDouble());
    }

    // Anything with item data can be a special item, and extras of it would be a dupe
    protected static boolean canAddExtra(ItemStack item) {
        return item.getMaxStackSize() > 1 && !item.hasItemMeta();
    }

    protected static void add(ItemStack item, int extra) {
        item.setAmount(Math.min(item.getMaxStackSize(), item.getAmount() + extra));
    }

    protected static List<ItemStack> naturalDrops(EntityDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof InventoryHolder) return List.of();
        List<ItemStack> carried = carried(victim.getEquipment());
        return event.getDrops().stream()
                .filter(TitleBuff::canAddExtra)
                // a mob can pick up a whole stack that a player dropped
                .filter(drop -> carried.stream().noneMatch(drop::isSimilar))
                .toList();
    }

    private static List<ItemStack> carried(EntityEquipment equipment) {
        if (equipment == null) return List.of();
        return Stream.concat(Stream.of(equipment.getItemInMainHand(), equipment.getItemInOffHand()),
                Stream.of(equipment.getArmorContents())).toList();
    }
}
