package com.anarchy.stack99;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.ShulkerBox;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Stack99 extends JavaPlugin implements Listener {

    private static final int MAX_STACK = 99;
    private NamespacedKey kitItemKey;

    @Override
    public void onEnable() {
        this.kitItemKey = new NamespacedKey(this, "kit99_item");
        Bukkit.getPluginManager().registerEvents(this, this);

        // Bộ quét tự động mỗi 5 tick (0.25 giây): Bắt mọi trường hợp nhận đồ từ /give, /dupe, /ah, Bottle Exp...
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                updateInventory(player);
                if (player.getItemOnCursor().getType() == Material.AIR) {
                    autoMergeInventory(player);
                }
            }
        }, 5L, 5L);

        getLogger().info("Stack99 da duoc kich hoat!");
    }

    private void applyMaxStack(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return;
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (meta.getPersistentDataContainer().has(kitItemKey, PersistentDataType.BYTE)) return;

            boolean changed = false;
            if (!Objects.equals(meta.getMaxStackSize(), MAX_STACK)) {
                meta.setMaxStackSize(MAX_STACK);
                changed = true;
            }
            if (meta instanceof Damageable damageable && damageable.hasDamage() && damageable.getDamage() == 0) {
                damageable.resetDamage();
                changed = true;
            }
            if (changed) {
                item.setItemMeta(meta);
            }
        }
    }

    // Kiểm tra 2 vật phẩm có thể gộp vào nhau không (ép gộp mọi đồ cùng loại, cùng tên, cùng enchant)
    private boolean canMerge(ItemStack a, ItemStack b) {
        if (a == null || b == null || a.getType() == Material.AIR || b.getType() == Material.AIR) return false;
        if (a.getType() != b.getType()) return false;

        applyMaxStack(a);
        applyMaxStack(b);

        ItemMeta metaA = a.getItemMeta();
        ItemMeta metaB = b.getItemMeta();
        if (metaA == null || metaB == null) return true;

        // Không gộp đồ đang nằm trong Shulker Kit chưa mở
        if (metaA.getPersistentDataContainer().has(kitItemKey, PersistentDataType.BYTE)
                || metaB.getPersistentDataContainer().has(kitItemKey, PersistentDataType.BYTE)) {
            return false;
        }

        // Không gộp 2 Shulker Box khác ruột nhau
        if (metaA instanceof BlockStateMeta || metaB instanceof BlockStateMeta) {
            return a.isSimilar(b);
        }

        String nameA = metaA.hasDisplayName() ? metaA.getDisplayName() : "";
        String nameB = metaB.hasDisplayName() ? metaB.getDisplayName() : "";

        return nameA.equals(nameB) && metaA.getEnchants().equals(metaB.getEnchants());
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
                if (player.getItemOnCursor().getType() == Material.AIR) {
                    autoMergeInventory(player);
                }
            }
        });
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        scheduleUpdate(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockDrop(BlockDropItemEvent event) {
        for (Item droppedEntity : event.getItems()) {
            ItemStack stack = droppedEntity.getItemStack();
            applyMaxStack(stack);
            droppedEntity.setItemStack(stack);
        }
        scheduleUpdate(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDrop(PlayerDropItemEvent event) {
        ItemStack stack = event.getItemDrop().getItemStack();
        applyMaxStack(stack);
        event.getItemDrop().setItemStack(stack);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        ItemStack stack = event.getEntity().getItemStack();
        applyMaxStack(stack);
        event.getEntity().setItemStack(stack);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemMerge(ItemMergeEvent event) {
        ItemStack source = event.getEntity().getItemStack();
        ItemStack target = event.getTarget().getItemStack();
        applyMaxStack(source);
        applyMaxStack(target);
        event.getEntity().setItemStack(source);
        event.getTarget().setItemStack(target);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        ItemStack item = event.getItem().getItemStack();
        applyMaxStack(item);
        event.getItem().setItemStack(item);
        if (event.getEntity() instanceof Player player) {
            scheduleUpdate(player);
        }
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

        if ((current == null || current.getType() == Material.AIR)
                && cursor != null && cursor.getType() != Material.AIR
                && cursor.getAmount() > 64
                && event.isLeftClick()
                && event.getSlotType() != InventoryType.SlotType.ARMOR
                && event.getSlotType() != InventoryType.SlotType.RESULT) {
            event.setCancelled(true);
            applyMaxStack(cursor);
            event.setCurrentItem(cursor.clone());
            player.setItemOnCursor(null);
            player.updateInventory();
            return;
        }

        if (canMerge(current, cursor) && current.getAmount() < MAX_STACK) {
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
                return;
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
ItemStack cursor = event.getCursor();
ItemStack current = event.getCurrentItem();
if (cursor != null && cursor.getType() != Material.AIR) {
applyMaxStack(cursor);
if (event.isShiftClick() && cursor.getAmount() == cursor.getType().getMaxStackSize() && cursor.getAmount() > 1) {
cursor.setAmount(MAX_STACK);
}
event.setCursor(cursor);
}
if (current != null && current.getType() != Material.AIR) {
applyMaxStack(current);
event.setCurrentItem(current);
}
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
@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
public void onItemDamage(PlayerItemDamageEvent event) {
ItemStack item = event.getItem();
if (item.getAmount() <= 1) return;
ItemMeta meta = item.getItemMeta();
if (!(meta instanceof Damageable damageable)) return;
int maxDurability = item.getType().getMaxDurability();
if (maxDurability <= 0) return;
int currentDamage = damageable.getDamage();
int incomingDamage = event.getDamage();
if (currentDamage + incomingDamage >= maxDurability) {
event.setCancelled(true);
int remainingAmount = item.getAmount() - 1;
item.setAmount(remainingAmount);
damageable.resetDamage();
item.setItemMeta(meta);
String itemName = meta.hasDisplayName() ? meta.getDisplayName() : item.getType().name();
event.getPlayer().sendMessage("§c§l[Stack99] §eBạn đã vỡ 1 " + itemName + "§e, còn lại §f§l" + remainingAmount + "§e!");
}
}
private ItemStack makeItem(Material material, String name, Enchantment... enchants) {
boolean hasDurability = material.getMaxDurability() > 0;
ItemStack item = new ItemStack(material, hasDurability ? 1 : MAX_STACK);
ItemMeta meta = item.getItemMeta();
if (meta != null) {
meta.setDisplayName(name);
for (Enchantment enchant : enchants) {
meta.addEnchant(enchant, enchant.getMaxLevel(), true);
}
if (hasDurability) {
meta.getPersistentDataContainer().set(kitItemKey, PersistentDataType.BYTE, (byte) 1);
} else {
meta.setMaxStackSize(MAX_STACK);
}
item.setItemMeta(meta);
}
return item;
}
private void restoreKit99Items(Inventory inv) {
for (int i = 0; i < inv.getSize(); i++) {
ItemStack item = inv.getItem(i);
if (item == null || item.getType() == Material.AIR) continue;
ItemMeta meta = item.getItemMeta();
if (meta != null && meta.getPersistentDataContainer().has(kitItemKey, PersistentDataType.BYTE)) {
meta.getPersistentDataContainer().remove(kitItemKey);
meta.setMaxStackSize(MAX_STACK);
item.setItemMeta(meta);
item.setAmount(MAX_STACK);
inv.setItem(i, item);
}
}
}
@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
public void onPlaceKitShulker(BlockPlaceEvent event) {
Block block = event.getBlockPlaced();
if (block.getState() instanceof ShulkerBox) {
Bukkit.getScheduler().runTask(this, () -> {
if (block.getState() instanceof ShulkerBox box) {
restoreKit99Items(box.getInventory());
}
});
}
}
@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
public void onOpenKitShulker(InventoryOpenEvent event) {
if (event.getInventory().getHolder() instanceof ShulkerBox) {
restoreKit99Items(event.getInventory());
}
}
private ItemStack buildCpvpShulker(Material color, String name, boolean netherite) {
ItemStack shulker = new ItemStack(color, 1);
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
ItemStack shulker = new ItemStack(Material.YELLOW_SHULKER_BOX, 1);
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
meta.setBlockState(box);
meta.setMaxStackSize(MAX_STACK);
shulker.setItemMeta(meta);
return shulker;
}
private void giveItem(Player player, ItemStack item) {
Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
for (ItemStack leftover : leftovers.values()) {
player.getWorld().dropItemNaturally(player.getLocation(), leftover);
}
}
private boolean autoMergeInventory(Player player) {
PlayerInventory inv = player.getInventory();
boolean changed = false;
for (int i = 0; i < 36; i++) {
ItemStack current = inv.getItem(i);
if (current == null || current.getType() == Material.AIR || current.getAmount() >= MAX_STACK) continue;
for (int j = i + 1; j < 36; j++) {
ItemStack other = inv.getItem(j);
if (other == null || other.getType() == Material.AIR) continue;
try {
if (canMerge(current, other)) {
int space = MAX_STACK - current.getAmount();
int transfer = Math.min(space, other.getAmount());
current.setAmount(current.getAmount() + transfer);
other.setAmount(other.getAmount() - transfer);
if (other.getAmount() <= 0) inv.setItem(j, null);
changed = true;
if (current.getAmount() >= MAX_STACK) break;
}
} catch (Exception ignored) {}
}
}
if (changed) {
player.updateInventory();
}
return changed;
}
private void stackInventory(Player player) {
for (int i = 0; i < 36; i++) {
try { applyMaxStack(player.getInventory().getItem(i)); } catch (Exception ignored) {}
}
autoMergeInventory(player);
player.sendMessage("§a§l[Stack99] §eĐã gộp toàn bộ vật phẩm thành stack tối đa §f§l99§e!");
}
@Override
public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
if (command.getName().equalsIgnoreCase("stack")) {
if (!(sender instanceof Player player)) return true;
stackInventory(player);
return true;
}
if (command.getName().equalsIgnoreCase("kit99")) {
if (!(sender instanceof Player player)) return true;
if (!player.isOp()) {
player.sendMessage("§cUnknown or incomplete command, see below for error");
return true;
}
List<String> argList = Arrays.asList(args);
if (argList.isEmpty()) {
player.sendMessage("§eDùng: §b/kit99 ntr§e, §9/kit99 diamonds§e, §e/kit99 3");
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
