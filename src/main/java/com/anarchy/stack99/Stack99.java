package com.anarchy.stack99;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Stack99 extends JavaPlugin implements Listener {

    private static final int MAX_STACK = 99;

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("Stack99 da duoc kich hoat!");
    }

    private void applyMaxStack(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return;
        ItemMeta meta = item.getItemMeta();
        if (meta != null && !Objects.equals(meta.getMaxStackSize(), MAX_STACK)) {
            meta.setMaxStackSize(MAX_STACK);
            item.setItemMeta(meta);
        }
    }

    private void updateInventory(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            applyMaxStack(item);
        }
        for (ItemStack item : player.getInventory().getArmorContents()) {
            applyMaxStack(item);
        }
        applyMaxStack(player.getItemOnCursor());
    }

    private void scheduleUpdate(Player player) {
        Bukkit.getScheduler().runTask(this, () -> {
            if (player.isOnline()) {
                updateInventory(player);
            }
        });
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        updateInventory(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        ItemStack item = event.getItem().getItemStack();
        applyMaxStack(item);
        event.getItem().setItemStack(item);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        applyMaxStack(event.getCurrentItem());
        applyMaxStack(event.getCursor());

        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (event.getSlotType() == InventoryType.SlotType.ARMOR
                && event.getClickedInventory() == player.getInventory()) {
            ItemStack cursor = event.getCursor();
            if (isArmor(cursor) && matchesArmorSlot(cursor, event.getSlot())) {
                event.setCancelled(true);
                ItemStack current = event.getCurrentItem();
                event.setCurrentItem(cursor.clone());
                if (current == null || current.getType() == Material.AIR) {
                    player.setItemOnCursor(null);
                } else {
                    player.setItemOnCursor(current.clone());
                }
                player.updateInventory();
                scheduleUpdate(player);
                return;
            }
        }

        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();

        if (current != null && cursor != null
                && current.getType() != Material.AIR
                && cursor.getType() != Material.AIR
                && current.isSimilar(cursor)
                && current.getAmount() < MAX_STACK) {

            int space = MAX_STACK - current.getAmount();
            int transfer = Math.min(space, cursor.getAmount());

            if (transfer > 0) {
                event.setCancelled(true);
                current.setAmount(current.getAmount() + transfer);
                cursor.setAmount(cursor.getAmount() - transfer);
                if (cursor.getAmount() == 0) {
                    player.setItemOnCursor(null);
                }
                player.updateInventory();
            }
        }
        scheduleUpdate(player);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        for (ItemStack item : event.getNewItems().values()) {
            applyMaxStack(item);
        }
        if (event.getWhoClicked() instanceof Player player) {
            scheduleUpdate(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCreative(InventoryCreativeEvent event) {
        applyMaxStack(event.getCurrentItem());
        applyMaxStack(event.getCursor());
        if (event.getWhoClicked() instanceof Player player) {
            scheduleUpdate(player);
        }
    }

    private boolean isArmor(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        EquipmentSlot slot = item.getType().getEquipmentSlot();
        return slot == EquipmentSlot.HEAD
                || slot == EquipmentSlot.CHEST
                || slot == EquipmentSlot.LEGS
                || slot == EquipmentSlot.FEET;
    }

    private boolean matchesArmorSlot(ItemStack item, int slot) {
        EquipmentSlot equipmentSlot = item.getType().getEquipmentSlot();
        return switch (slot) {
            case 39 -> equipmentSlot == EquipmentSlot.HEAD;
            case 38 -> equipmentSlot == EquipmentSlot.CHEST;
            case 37 -> equipmentSlot == EquipmentSlot.LEGS;
            case 36 -> equipmentSlot == EquipmentSlot.FEET;
            default -> false;
        };
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onRightClickArmor(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() == null) return;

        ItemStack item = event.getItem();
        if (!isArmor(item) || item.getAmount() == 1) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        PlayerInventory inv = player.getInventory();
        EquipmentSlot armorSlot = item.getType().getEquipmentSlot();
        ItemStack currentArmor = inv.getItem(armorSlot);

        inv.setItem(armorSlot, item.clone());
        inv.setItem(event.getHand(), currentArmor);

        player.updateInventory();
        scheduleUpdate(player);
    }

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
                if (!player.isOnline()) return;
                if (targetSlot != null && inv.getItem(targetSlot).getType() == Material.AIR) {
                    inv.setItem(targetSlot, remaining);
                } else {
                    giveItem(player, remaining);
                }
                player.updateInventory();
            }, 1L);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlaceKitShulker(BlockPlaceEvent event) {
        ItemStack handItem = event.getItemInHand();
        if (!handItem.hasItemMeta() || !handItem.getItemMeta().hasDisplayName()) return;

        String name = handItem.getItemMeta().getDisplayName();
        if (!(event.getBlockPlaced().getState() instanceof ShulkerBox placedBox)) return;

        Inventory inv = placedBox.getInventory();
        Enchantment prot = Enchantment.PROTECTION;
        Enchantment unb = Enchantment.UNBREAKING;
        Enchantment mend = Enchantment.MENDING;

        if (name.equals("§b§lkit ntr cpvp by pminh") || name.equals("§9§lkit diamonds cpvp by pminh")) {
            boolean ntr = name.equals("§b§lkit ntr cpvp by pminh");
            inv.setItem(0, makeItem(ntr ? Material.NETHERITE_HELMET : Material.DIAMOND_HELMET, "§bMũ của pminh", prot, unb, mend, Enchantment.RESPIRATION, Enchantment.AQUA_AFFINITY));
            inv.setItem(1, makeItem(ntr ? Material.NETHERITE_CHESTPLATE : Material.DIAMOND_CHESTPLATE, "§bÁo ngực của tui=)", prot, unb, mend));
            inv.setItem(2, makeItem(ntr ? Material.NETHERITE_LEGGINGS : Material.DIAMOND_LEGGINGS, "§bQuần by pminh", Enchantment.BLAST_PROTECTION, unb, mend, Enchantment.SWIFT_SNEAK));
            inv.setItem(3, makeItem(ntr ? Material.NETHERITE_BOOTS : Material.DIAMOND_BOOTS, "§bDép của pminh", prot, unb, mend, Enchantment.FEATHER_FALLING, Enchantment.DEPTH_STRIDER));
            inv.setItem(4, makeItem(Material.SHIELD, "§fKhiên by pminh", unb, mend));
            inv.setItem(5, makeItem(ntr ? Material.NETHERITE_SWORD : Material.DIAMOND_SWORD, "§c§lVuacheat by pminh", Enchantment.SHARPNESS, unb, mend, Enchantment.KNOCKBACK, Enchantment.SWEEPING_EDGE));
            inv.setItem(6, makeItem(Material.BOW, "§fCung by pminh", Enchantment.POWER, unb, mend, Enchantment.PUNCH, Enchantment.FLAME));
            inv.setItem(7, makeItem(Material.CROSSBOW, "§fNỏ by pminh", Enchantment.QUICK_CHARGE, Enchantment.MULTISHOT, unb, mend));
            inv.setItem(8, makeItem(ntr ? Material.NETHERITE_PICKAXE : Material.DIAMOND_PICKAXE, "§d§lcúp 32k=)", Enchantment.EFFICIENCY, unb, mend, Enchantment.FORTUNE));
        } else if (name.equals("§e§lchống cpvp by pminh")) {
            inv.setItem(0, makeItem(Material.NETHERITE_SHOVEL, "§bXẻng by pminh", Enchantment.EFFICIENCY, unb, mend, Enchantment.SILK_TOUCH));
            inv.setItem(10, makeItem(Material.FLINT_AND_STEEL, "§7Bật lửa by pminh", unb, mend));
            inv.setItem(17, makeItem(Material.NETHERITE_HELMET, "§bMũ của pminh", prot, unb, mend, Enchantment.RESPIRATION, Enchantment.AQUA_AFFINITY));
            inv.setItem(26, makeItem(Material.NETHERITE_PICKAXE, "§d§lcúp 32k=)", Enchantment.EFFICIENCY, unb, mend, Enchantment.SILK_TOUCH));
        }
    }

    private ItemStack makeItem(Material material, String name, Enchantment... enchants) {
        ItemStack item = new ItemStack(material, MAX_STACK);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setMaxStackSize(MAX_STACK);
            for (Enchantment enchant : enchants) {
                meta.addEnchant(enchant, enchant.getMaxLevel(), true);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack buildCpvpShulker(Material color, String name, boolean netherite) {
        ItemStack shulker = new ItemStack(color, MAX_STACK);
        BlockStateMeta meta = (BlockStateMeta) shulker.getItemMeta();
        meta.setDisplayName(name);

        ShulkerBox box = (ShulkerBox) meta.getBlockState();
        Inventory inv = box.getInventory();

        Enchantment prot = Enchantment.PROTECTION;
        Enchantment unb = Enchantment.UNBREAKING;
        Enchantment mend = Enchantment.MENDING;

        Material helm = netherite ? Material.NETHERITE_HELMET : Material.DIAMOND_HELMET;
        Material chest = netherite ? Material.NETHERITE_CHESTPLATE : Material.DIAMOND_CHESTPLATE;
        Material legs = netherite ? Material.NETHERITE_LEGGINGS : Material.DIAMOND_LEGGINGS;
        Material boots = netherite ? Material.NETHERITE_BOOTS : Material.DIAMOND_BOOTS;
        Material sword = netherite ? Material.NETHERITE_SWORD : Material.DIAMOND_SWORD;
        Material pick = netherite ? Material.NETHERITE_PICKAXE : Material.DIAMOND_PICKAXE;

        inv.setItem(0, makeItem(helm, "§bMũ của pminh", prot, unb, mend, Enchantment.RESPIRATION, Enchantment.AQUA_AFFINITY));
        inv.setItem(1, makeItem(chest, "§bÁo ngực của tui=)", prot, unb, mend));
        inv.setItem(2, makeItem(legs, "§bQuần by pminh", Enchantment.BLAST_PROTECTION, unb, mend, Enchantment.SWIFT_SNEAK));
        inv.setItem(3, makeItem(boots, "§bDép của pminh", prot, unb, mend, Enchantment.FEATHER_FALLING, Enchantment.DEPTH_STRIDER));
        inv.setItem(4, makeItem(Material.SHIELD, "§fKhiên by pminh", unb, mend));
        inv.setItem(5, makeItem(sword, "§c§lVuacheat by pminh", Enchantment.SHARPNESS, unb, mend, Enchantment.KNOCKBACK, Enchantment.SWEEPING_EDGE));
        inv.setItem(6, makeItem(Material.BOW, "§fCung by pminh", Enchantment.POWER, unb, mend, Enchantment.PUNCH, Enchantment.FLAME));
        inv.setItem(7, makeItem(Material.CROSSBOW, "§fNỏ by pminh", Enchantment.QUICK_CHARGE, Enchantment.MULTISHOT, unb, mend));
        inv.setItem(8, makeItem(pick, "§d§lcúp 32k=)", Enchantment.EFFICIENCY, unb, mend, Enchantment.FORTUNE));

        for (int i = 9; i < 18; i++) {
            inv.setItem(i, makeItem(Material.TOTEM_OF_UNDYING, "§6Vật tổ bất tử by pminh"));
        }

        inv.setItem(18, makeItem(Material.END_CRYSTAL, "§dCrystal by pminh"));
        inv.setItem(19, makeItem(Material.END_CRYSTAL, "§dCrystal by pminh"));
        inv.setItem(20, makeItem(Material.END_CRYSTAL, "§dCrystal by pminh"));
        inv.setItem(21, makeItem(Material.OBSIDIAN, "§5Obsidian by pminh"));
        inv.setItem(22, makeItem(Material.OBSIDIAN, "§5Obsidian by pminh"));
        inv.setItem(23, makeItem(Material.OBSIDIAN, "§5Obsidian by pminh"));
        inv.setItem(24, makeItem(Material.ENDER_PEARL, "§3Phase giúp bạn sống lâu"));
        inv.setItem(25, makeItem(Material.ENCHANTED_GOLDEN_APPLE, "§6§lGap Made In My Clan"));
        inv.setItem(26, makeItem(Material.GOLDEN_APPLE, "§eGap Made In My Clan"));

        meta.setBlockState(box);
        meta.setMaxStackSize(MAX_STACK);
        shulker.setItemMeta(meta);
        return shulker;
    }

    private ItemStack buildAntiCpvpShulker() {
        ItemStack shulker = new ItemStack(Material.YELLOW_SHULKER_BOX, MAX_STACK);
        BlockStateMeta meta = (BlockStateMeta) shulker.getItemMeta();
        meta.setDisplayName("§e§lchống cpvp by pminh");

        ShulkerBox box = (ShulkerBox) meta.getBlockState();
        Inventory inv = box.getInventory();

        Enchantment prot = Enchantment.PROTECTION;
        Enchantment unb = Enchantment.UNBREAKING;
        Enchantment mend = Enchantment.MENDING;

        inv.setItem(0, makeItem(Material.NETHERITE_SHOVEL, "§bXẻng by pminh", Enchantment.EFFICIENCY, unb, mend, Enchantment.SILK_TOUCH));
        for (int i = 1; i < 8; i++) {
            inv.setItem(i, makeItem(Material.COBWEB, "§fMạng nhện by pminh"));
        }
        inv.setItem(8, makeItem(Material.WATER_BUCKET, "§9Xô nước by pminh"));
        inv.setItem(9, makeItem(Material.LAVA_BUCKET, "§cXô dung nham by pminh"));
        inv.setItem(10, makeItem(Material.FLINT_AND_STEEL, "§7Bật lửa by pminh", unb, mend));

        for (int i = 11; i <= 13; i++) {
            inv.setItem(i, makeItem(Material.REDSTONE, "§cBụi đá đỏ by pminh"));
        }
        for (int i = 14; i <= 16; i++) {
            inv.setItem(i, makeItem(Material.ENDER_PEARL, "§3Phase giúp bạn sống lâu"));
        }
        inv.setItem(17, makeItem(Material.NETHERITE_HELMET, "§bMũ của pminh", prot, unb, mend, Enchantment.RESPIRATION, Enchantment.AQUA_AFFINITY));

        for (int i = 18; i < 26; i++) {
            inv.setItem(i, makeItem(Material.MAGENTA_STAINED_GLASS, "§dKính tím by pminh"));
        }
        inv.setItem(26, makeItem(Material.NETHERITE_PICKAXE, "§d§lcúp 32k=)", Enchantment.EFFICIENCY, unb, mend, Enchantment.SILK_TOUCH));

         private void stackInventory(Player player) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < 36; i++) {
            try {
                applyMaxStack(inv.getItem(i));
            } catch (Exception ignored) {}
        }

        for (int i = 0; i < 36; i++) {
            ItemStack current = inv.getItem(i);
            if (current == null || current.getType() == Material.AIR || current.getAmount() >= MAX_STACK) continue;

            for (int j = i + 1; j < 36; j++) {
                ItemStack other = inv.getItem(j);
                if (other == null || other.getType() == Material.AIR || current.getType() != other.getType()) continue;

                try {
                    if (current.isSimilar(other)) {
                        int space = MAX_STACK - current.getAmount();
                        int transfer = Math.min(space, other.getAmount());
                        current.setAmount(current.getAmount() + transfer);
                        other.setAmount(other.getAmount() - transfer);
                        if (other.getAmount() <= 0) {
                            inv.setItem(j, null);
                        }
                        if (current.getAmount() >= MAX_STACK) {
                            break;
                        }
                    }
                } catch (Exception ignored) {
                }
            }
        }
        player.updateInventory();
        player.sendMessage("§a§l[Stack99] §eĐã gộp toàn bộ vật phẩm thành stack tối đa §f§l99§e!");
    }

                    other.setAmount(other.getAmount() - transfer);
                    if (other.getAmount() == 0) {
                        inv.setItem(j, null);
                    }
                    if (current.getAmount() >= MAX_STACK) {
                        break;
                    }
                }
            }
        }
        player.updateInventory();
        player.sendMessage("§a§l[Stack99] §eĐã gộp toàn bộ vật phẩm thành stack tối đa §f§l99§e!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("stack")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Lệnh này chỉ dùng được trong game!");
                return true;
            }
            stackInventory(player);
            return true;
        }

        if (command.getName().equalsIgnoreCase("kit99")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Lệnh này chỉ dùng được trong game!");
                return true;
            }

            if (!player.isOp()) {
                player.sendMessage("§cUnknown or incomplete command, see below for error");
                return true;
            }

            List<String> argList = Arrays.asList(args);
            if (argList.isEmpty()) {
                player.sendMessage("§eVui lòng chọn kit:");
                player.sendMessage("§b/kit99 ntr");
                player.sendMessage("§9/kit99 diamonds");
                player.sendMessage("§e/kit99 3");
                return true;
            }

            switch (argList.get(0).toLowerCase()) {
                case "ntr":
                    giveItem(player, buildCpvpShulker(Material.LIGHT_BLUE_SHULKER_BOX, "§b§lkit ntr cpvp by pminh", true));
                    player.sendMessage("§aĐã nhận kit ntr cpvp by pminh!");
                    return true;
                case "diamonds":
                    giveItem(player, buildCpvpShulker(Material.BLUE_SHULKER_BOX, "§9§lkit diamonds cpvp by pminh", false));
                    player.sendMessage("§aĐã nhận kit diamonds cpvp by pminh!");
                    return true;
                case "3":
                    giveItem(player, buildAntiCpvpShulker());
                    player.sendMessage("§aĐã nhận kit chống cpvp by pminh!");
                    return true;
                default:
                    player.sendMessage("§cKit không tồn tại!");
                    return true;
            }
        }
        return false;
    }
}
