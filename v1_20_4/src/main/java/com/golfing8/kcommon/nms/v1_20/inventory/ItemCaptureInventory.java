package com.golfing8.kcommon.nms.v1_20.inventory;

import com.golfing8.kcommon.nms.ItemCapturePlayer;
import net.minecraft.world.entity.player.Inventory;
import org.bukkit.craftbukkit.v1_20_R3.inventory.CraftInventoryPlayer;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;

/**
 * API agnostic item capture player
 */
public class ItemCaptureInventory extends CraftInventoryPlayer {
    private final ItemCapturePlayer player;

    public ItemCaptureInventory(Inventory inventory, ItemCapturePlayer player) {
        super(inventory);

        this.player = player;
    }

    @Override
    public @NotNull HashMap<Integer, ItemStack> addItem(ItemStack... items) {
        for (ItemStack item : items) {
            player.getInventoryItemHooks().forEach(consumer -> consumer.accept(item));
        }
        return new HashMap<>();
    }

    @Override
    public void setItem(int index, ItemStack item) {
        player.getInventoryItemHooks().forEach(consumer -> consumer.accept(item));
    }

    @Override
    public void setItemInHand(ItemStack stack) {
        player.getInventoryItemHooks().forEach(consumer -> consumer.accept(stack));
    }
}
