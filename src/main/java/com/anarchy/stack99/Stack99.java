    @EventHandler(priority = EventPriority.HIGHEST)
    public void onItemBreak(PlayerItemBreakEvent event) {
        ItemStack brokenItem = event.getBrokenItem();
        int amount = brokenItem.getAmount();

        if (amount > 1) {
            Player player = event.getPlayer();
            PlayerInventory inv = player.getInventory();

            // 1. Tìm chính xác ô mà món đồ vừa vỡ đang nằm trước khi nó biến mất
            EquipmentSlot brokenSlot = null;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack slotItem = inv.getItem(slot);
                if (slotItem != null && slotItem.equals(brokenItem)) {
                    brokenSlot = slot;
                    break;
                }
            }

            // 2. Tạo stack mới giảm đi 1 cái và reset độ bền về đầy 100% (damage = 0)
            ItemStack remaining = brokenItem.clone();
            remaining.setAmount(amount - 1);

            ItemMeta meta = remaining.getItemMeta();
            if (meta instanceof Damageable damageable) {
                damageable.setDamage(0);
                remaining.setItemMeta(meta);
            }
            applyMaxStack(remaining);

            // 3. Đặt lại ngay lập tức vào đúng ô giáp đó sau 1 tick (kiểm tra cả null lẫn AIR)
            final EquipmentSlot targetSlot = brokenSlot;
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (!player.isOnline()) return;

                if (targetSlot != null) {
                    ItemStack currentInSlot = inv.getItem(targetSlot);
                    if (currentInSlot == null || currentInSlot.getType() == Material.AIR) {
                        inv.setItem(targetSlot, remaining);
                        player.updateInventory();
                        return;
                    }
                }
                
                // Nếu ô đó bị lấp bởi đồ khác thì trả vào túi đồ
                giveItem(player, remaining);
                player.updateInventory();
            }, 1L);
        }
    }
