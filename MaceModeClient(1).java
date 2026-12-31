package example.macemode;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

/** One combined mace mode: stun slam on shields, mace smash, swap back. Singleplayer only. */
public class MaceModeClient implements ClientModInitializer {
    private static final double MIN_FALL = 1.5; // blocks fallen before it triggers
    private int returnSlot = -1;                // slot to go back to after a smash
    private boolean used = false;               // one smash per fall

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        // Off on servers and on worlds opened to LAN
        if (mc.player == null || mc.gameMode == null || !mc.hasSingleplayerServer()
                || mc.getSingleplayerServer().isPublished()) {
            returnSlot = -1;
            return;
        }
        var player = mc.player;

        if (player.onGround()) used = false;

        if (returnSlot >= 0 && used) {
            player.getInventory().setSelectedSlot(returnSlot);
            returnSlot = -1;
            return;
        }

        if (used || player.fallDistance < MIN_FALL || player.isFallFlying()) return;
        if (!(mc.hitResult instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof LivingEntity target) || !target.isAlive()) return;

        int mace = findSlot(mc, false);
        if (mace < 0) return;
        if (returnSlot < 0) returnSlot = player.getInventory().getSelectedSlot();

        // Shield up: hit with an axe first, then smash on a later tick
        int axe = findSlot(mc, true);
        if (target.isBlocking() && axe >= 0) {
            attack(mc, axe, target);
            return;
        }

        attack(mc, mace, target);
        used = true;
    }

    private void attack(Minecraft mc, int slot, LivingEntity target) {
        mc.player.getInventory().setSelectedSlot(slot);
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    private int findSlot(Minecraft mc, boolean axe) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (axe ? stack.is(ItemTags.AXES) : stack.is(Items.MACE)) return i;
        }
        return -1;
    }
}
