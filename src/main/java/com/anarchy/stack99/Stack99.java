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

    private void stackInventory(Player player) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < 36; i++) {
            try {
                applyMaxStack(inv.getItem(i));
            } catch (Exception ignored) {
            }
        }

        for (int i = 0; i < 36; i++) {
            ItemStack current = inv.getItem(i);
            if (current == null || current.getType() == Material.AIR || current.getAmount() >= MAX_STACK) {
                continue;
            }

            for (int j = i + 1; j < 36; j++) {
                ItemStack other = inv.getItem(j);
                if (other == null || other.getType() == Material.AIR || current.getType() != other.getType()) {
                    continue;
                }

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
