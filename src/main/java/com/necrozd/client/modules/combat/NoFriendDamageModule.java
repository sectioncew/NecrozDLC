package com.necrozd.client.modules.combat;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.social.SocialManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * NoFriendDamage — модули просто игнорируют друзей и стафф.
 * Проверка происходит в isValidTarget() каждого combat-модуля.
 * Никаких пакетных манипуляций — чистая клиентская фильтрация.
 */
public final class NoFriendDamageModule extends Module {

    private static volatile boolean protectFriends = true;
    private static volatile boolean protectStaff = true;

    private final BooleanSetting friendsSetting = add(new BooleanSetting(
            "protect_friends", "Protect Friends", "Защита друзей",
            "Combat modules ignore friends",
            "Боевые модули игнорируют друзей", true));

    private final BooleanSetting staffSetting = add(new BooleanSetting(
            "protect_staff", "Protect Staff", "Защита стаффа",
            "Combat modules ignore staff",
            "Боевые модули игнорируют стафф", true));

    public NoFriendDamageModule() {
        super("no_friend_damage", "No Friend Damage", "Защита друзей",
                "Combat modules ignore friends and staff",
                "Боевые модули игнорируют друзей и стафф",
                ModuleCategory.COMBAT, true);
    }

    @Override
    protected void onEnable() {
        sync();
    }

    @Override
    protected void onDisable() {
        protectFriends = false;
        protectStaff = false;
    }

    @Override
    public void onShutdown() {
        protectFriends = false;
        protectStaff = false;
    }

    private void sync() {
        protectFriends = friendsSetting.get();
        protectStaff = staffSetting.get();
    }

    /**
     * Вызывается из isValidTarget() каждого combat-модуля.
     * Возвращает true если сущность нужно игнорировать.
     */
    public static boolean isProtected(Entity entity) {
        if (!(entity instanceof PlayerEntity player)) return false;
        String name = player.getName().getString();
        if (protectFriends && SocialManager.isFriend(name)) return true;
        if (protectStaff && SocialManager.isStaff(name)) return true;
        return false;
    }
}