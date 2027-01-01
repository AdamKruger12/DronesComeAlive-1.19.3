package net.adam.dronescomealivemod.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class CraftingToolItem extends Item {
    public CraftingToolItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public @NotNull ItemStack getCraftingRemainingItem(ItemStack stack) {
        ItemStack remaining = stack.copyWithCount(1);
        remaining.setDamageValue(remaining.getDamageValue() + 1);
        return remaining.getDamageValue() >= remaining.getMaxDamage() ? ItemStack.EMPTY : remaining;
    }
}
