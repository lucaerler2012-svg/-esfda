package de.spearmace.v2;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class SpearMaceComboV2 implements ClientModInitializer {

    // Einstellungen
    private static final double SPEAR_HIT_RANGE = 6.0;   // Spieler/Mobs in dieser Entfernung zaehlen als "getroffen"
    private static final double MACE_REACH = 3.0;        // Mace-Reichweite
    private static final int TOTAL_CLICKS = 12;          // genau 12 Klicks
    private static final int CLICK_WINDOW_TICKS = 20;    // verteilt auf 20 Ticks = 1 Sekunde

    private boolean waiting = false;
    private int ticks = 0;
    private LivingEntity target = null;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null || mc.gameMode == null) {
            waiting = false;
            return;
        }

        if (!waiting) {
            if (!me.isUsingItem() || !isSpear(me.getMainHandItem())) return;

            LivingEntity hit = findHurtEntity(mc, me);
            if (hit == null) return;

            int maceSlot = findMaceSlot(me);
            if (maceSlot < 0) return;

            me.getInventory().setSelectedSlot(maceSlot);
            target = hit;
            ticks = 0;
            waiting = true;
            return;
        }

        ticks++;
        if (ticks > CLICK_WINDOW_TICKS || target == null || target.isRemoved()
                || !target.isAlive() || !me.getMainHandItem().is(Items.MACE)) {
            waiting = false;
            return;
        }

        // Klicks gleichmaessig verteilen: insgesamt genau TOTAL_CLICKS in CLICK_WINDOW_TICKS
        int clicksNow = (TOTAL_CLICKS * ticks) / CLICK_WINDOW_TICKS
                - (TOTAL_CLICKS * (ticks - 1)) / CLICK_WINDOW_TICKS;
        for (int i = 0; i < clicksNow; i++) {
            if (me.distanceTo(target) <= MACE_REACH) {
                mc.gameMode.attack(me, target);
            }
        }
    }

    private static LivingEntity findHurtEntity(Minecraft mc, LocalPlayer me) {
        LivingEntity best = null;
        double bestDist = SPEAR_HIT_RANGE;
        for (LivingEntity other : mc.level.getEntitiesOfClass(LivingEntity.class,
                me.getBoundingBox().inflate(SPEAR_HIT_RANGE))) {
            if (other == me || other.hurtTime <= 0) continue;
            double d = me.distanceTo(other);
            if (d <= bestDist) {
                bestDist = d;
                best = other;
            }
        }
        return best;
    }

    private static int findMaceSlot(LocalPlayer me) {
        for (int i = 0; i < 9; i++) {
            if (me.getInventory().getItem(i).is(Items.MACE)) return i;
        }
        return -1;
    }

    private static boolean isSpear(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_spear");
    }
}
