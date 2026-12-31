package net.adam.dronescomealivemod.entity;

import net.adam.dronescomealivemod.item.SurveyTabletItem.SurveyArea;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Behaviours a drone can be programmed with at the Drone Programming Bench. */
public enum DroneProgram {
    NONE(false),
    COLLECTOR(false),
    HARVESTER(false),
    MINER(false),
    COMBAT(true),
    SENTRY(false);

    /** Programs a player can pick in the programming screen, in display order. */
    public static final DroneProgram[] SELECTABLE = {COLLECTOR, HARVESTER, MINER, COMBAT, SENTRY};

    private static final String ITEM_TAG = "DroneProgram";
    private static final String WORK_AREA_TAG = "WorkArea";

    private final boolean implemented;

    DroneProgram(boolean implemented) {
        this.implemented = implemented;
    }

    /** False for programs that can be selected but whose behaviour isn't built yet (the drone just hovers). */
    public boolean isImplemented() {
        return this.implemented;
    }

    /** Programs that work inside an area scanned with a Survey Tablet. */
    public boolean usesWorkArea() {
        return this == HARVESTER || this == MINER;
    }

    @Nullable
    public static SurveyArea workAreaFrom(ItemStack stack) {
        return SurveyArea.fromTag(stack.getTagElement(WORK_AREA_TAG));
    }

    public static void writeWorkArea(ItemStack stack, @Nullable SurveyArea area) {
        if (area == null) {
            stack.removeTagKey(WORK_AREA_TAG);
        } else {
            stack.addTagElement(WORK_AREA_TAG, area.toTag());
        }
    }

    public Component displayName() {
        return Component.translatable("drone_program.dronescomealivemod." + this.serializedName());
    }

    public Component description() {
        return Component.translatable("drone_program.dronescomealivemod." + this.serializedName() + ".description");
    }

    public String serializedName() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static DroneProgram byName(String name) {
        for (DroneProgram program : values()) {
            if (program.serializedName().equals(name)) {
                return program;
            }
        }
        return NONE;
    }

    public static DroneProgram byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : NONE;
    }

    public static DroneProgram fromStack(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? byName(tag.getString(ITEM_TAG)) : NONE;
    }

    public void writeTo(ItemStack stack) {
        if (this == NONE) {
            stack.removeTagKey(ITEM_TAG);
        } else {
            stack.getOrCreateTag().putString(ITEM_TAG, this.serializedName());
        }
    }
}
