package com.anarchy.stack99;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public class Stack99 extends JavaPlugin implements Listener {

    private final int MAX_STACK = 99;

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("Plugin Stack99 đã được kích hoạt!");
    }

    private void applyMaxStack(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return;
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (!meta.hasMaxStackSize() || meta.getMaxStackSize() != MAX_STACK) {
                meta.setMaxStackSize(MAX_STACK);
                item.setItemMeta(meta);
            }
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        for (ItemStack item : event.getPlayer().getInventory().getContents()) {
            applyMaxStack(item);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        applyMaxStack(event.getItem().getItemStack());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCreative(InventoryCreativeEvent event) {
        applyMaxStack(event.getCurrentItem());
        applyMaxStack(event.getCursor());
    }

    // Ép mặc nguyên cả stack giáp khi cầm trên tay bấm chuột phải
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRightClickArmor(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || item.getType() == Material.AIR || item.getAmount() == 1) return;

        EquipmentSlot slot = item.getType().getEquipmentSlot();
        if (slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET) {
            event.setCancelled(true);
            Player player = event.getPlayer();
            PlayerInventory inv = player.getInventory();
            ItemStack currentArmor = inv.getItem(slot);

            inv.setItem(slot, item.clone());
            if (event.getHand() != null) {
                inv.setItem(event.getHand(), currentArmor);
            }
            player.updateInventory();
        }
    }

    // Ép gộp đồ và ép đặt nguyên stack vào ô mặc giáp khi click chuột trong túi đồ
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();

        applyMaxStack(current);
        applyMaxStack(cursor);

        if (!(event.getWhoClicked() instanceof Player player)) return;

        // 1. Khi bấm thả cả stack giáp vào ô mặc giáp (SlotType.ARMOR)
        if (event.getSlotType() == InventoryType.SlotType.ARMOR && cursor != null && cursor.getType() != Material.AIR) {
            EquipmentSlot slot = cursor.getType().getEquipmentSlot();
            if (slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET) {
                event.setCancelled(true);
                if (current != null && current.isSimilar(cursor) && current.getAmount() < MAX_STACK) {
                    int space = MAX_STACK - current.getAmount();
                    int transfer = Math.min(space, cursor.getAmount());
                    current.setAmount(current.getAmount() + transfer);
                    cursor.setAmount(cursor.getAmount() - transfer);
                    if (cursor.getAmount() == 0) {
                        player.setItemOnCursor(new ItemStack(Material.AIR));
                    }
                } else {
                    ItemStack temp = current != null ? current.clone() : new ItemStack(Material.AIR);
                    event.setCurrentItem(cursor.clone());
                    player.setItemOnCursor(temp);
                }
                player.updateInventory();
                return;
            }
        }

        // 2. Khi cầm 2 món giống nhau đè lên nhau trong túi đồ
        if (current != null && cursor != null && current.getType() != Material.AIR && cursor.getType() != Material.AIR) {
            if (current.isSimilar(cursor) && current.getAmount() < MAX_STACK) {
                int space = MAX_STACK - current.getAmount();
                int transfer = Math.min(space, cursor.getAmount());
                if (transfer > 0) {
                    event.setCancelled(true);
                    current.setAmount(current.getAmount() + transfer);
                    cursor.setAmount(cursor.getAmount() - transfer);
                    if (cursor.getAmount() == 0) {
                        player.setItemOnCursor(new ItemStack(Material.AIR));
                    }
                    player.updateInventory();
                }
            }
        }
    }

    // Tự động trừ 1 và giữ nguyên vị trí trên người khi giáp/công cụ hỏng 1 cái
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onItemBreak(PlayerItemBreakEvent event) {
        ItemStack brokenItem = event.getBrokenItem();
        int amount = brokenItem.getAmount();

        if (amount > 1) {
            ItemStack remaining = brokenItem.clone();
            remaining.setAmount(amount - 1);

            ItemMeta meta = remaining.getItemMeta();
            if (meta instanceof Damageable damageable) {
                damageable.setDamage(0);
                remaining.setItemMeta(meta);
            }
            applyMaxStack(remaining);

            Player player = event.getPlayer();
            PlayerInventory inv = player.getInventory();

            EquipmentSlot brokenSlot = null;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (brokenItem.equals(inv.getItem(slot))) {
                    brokenSlot = slot;
                    break;
                }
            }

            final EquipmentSlot targetSlot = brokenSlot;
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (targetSlot != null && inv.getItem(targetSlot).getType() == Material.AIR) {
                    inv.setItem(targetSlot, remaining);
                } else {
                    inv.addItem(remaining);
                }
            }, 1L);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("stack")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Lệnh này chỉ dùng được trong game!");
                return true;
            }
            PlayerInventory inv = player.getInventory();
            ItemStack[] contents = inv.getStorageContents();

            for (ItemStack item : contents) {
                applyMaxStack(item);
            }

            for (int i = 0; i != contents.length; i++) {
                ItemStack current = contents[i];
                if (current == null || current.getType() == Material.AIR || current.getAmount() >= MAX_STACK) continue;

                for (int j = i + 1; j != contents.length; j++) {
                    ItemStack other = contents[j];
                    if (other == null || other.getType() == Material.AIR) continue;

                    if (current.isSimilar(other)) {
                        int space = MAX_STACK - current.getAmount();
                        if (space > 0) {
                            int transfer = Math.min(space, other.getAmount());
                            current.setAmount(current.getAmount() + transfer);
                            other.setAmount(other.getAmount() - transfer);
                            if (other.getAmount() == 0) {
                                contents[j] = null;
                            }
                        }
                    }
                }
            }
            inv.setStorageContents(contents);
            player.sendMessage("§a§l[Stack99] §eĐã gộp toàn bộ vật phẩm trong túi đồ thành stack tối đa §f§l99§e!");
            return true;
        }
        return false;
    }
}
