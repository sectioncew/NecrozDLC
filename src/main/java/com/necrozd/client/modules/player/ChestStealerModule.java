package com.necrozd.client.modules.player;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Automatically shifts-clicks items out of an open container.
 *
 * LIMITATIONS:
 * - Singleplayer only.
 * - Works with generic containers (chests, barrels, shulkers).
 * - Does not bypass server-side anti-cheat; will not work on public servers.
 */
public final class ChestStealerModule extends Module {

    private final NumberSetting delay = add(NumberSetting.ofInt(
            "delay", "Delay (ms)", "Задержка (мс)",
            "Time between clicks in milliseconds.",
            "Время между кликами в миллисекундах.",
            100, 0, 1000, "ms"));

    private final BooleanSetting onlyValuables = add(new BooleanSetting(
            "valuables", "Only valuables", "Только ценное",
            "Only take diamonds, netherite, emeralds, gold and enchanted items.",
            "Брать только алмазы, незерит, изумруды, золото и зачарованные предметы.",
            false));

    private long lastClickTime;

    public ChestStealerModule() {
        super("chest_stealer", "Chest Stealer", "Кража из сундуков",
                "Automatically takes items from open chests. Singleplayer only.",
                "Автоматически забирает предметы из открытых сундуков. Только singleplayer.",
                ModuleCategory.PLAYER, false);
    }

    @Override
    protected void onEnable() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || !client.isInSingleplayer()) {
            setEnabled(false);
            if (client != null && client.player != null) {
                client.player.sendMessage(
                        Text.literal("§c[NECROZDLC] Chest Stealer: singleplayer only"), false);
            }
            return;
        }
        lastClickTime = 0L;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) {
            return;
        }
        if (!client.isInSingleplayer()) {
            setEnabled(false);
            return;
        }
        ClientPlayerEntity player = client.player;
        ScreenHandler handler = player.currentScreenHandler;
        if (!(handler instanceof GenericContainerScreenHandler container)) {
            return;
        }
        if (System.currentTimeMillis() - lastClickTime < delay.getInt()) {
            return;
        }

        int playerSlotStart = container.slots.size() - 36;
        List<Slot> slots = container.slots;
        for (int i = 0; i < playerSlotStart; i++) {
            Slot slot = slots.get(i);
            if (slot == null) {
                continue;
            }
            ItemStack stack = slot.getStack();
            if (stack.isEmpty()) {
                continue;
            }
            if (onlyValuables.get() && !isValuable(stack)) {
                continue;
            }
            client.interactionManager.clickSlot(container.syncId, slot.id, 0,
                    SlotActionType.QUICK_MOVE, player);
            lastClickTime = System.currentTimeMillis();
            return;
        }
    }

    private boolean isValuable(ItemStack stack) {
        String id = stack.getItem().toString();
        if (stack.hasEnchantments()) {
            return true;
        }
        return id.contains("diamond") || id.contains("netherite")
                || id.contains("emerald") || id.contains("gold_ingot")
                || id.contains("gold_block") || id.contains("ancient_debris");
    }
}