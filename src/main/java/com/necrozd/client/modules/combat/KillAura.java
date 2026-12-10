private double getWeaponDamage(ItemStack stack) {
    if (stack.getItem() instanceof SwordItem) return 7.0;
    if (stack.getItem() instanceof AxeItem) return 9.0;
    return 1.0;
}

@Override
public void onEnable() {
    targets.clear();
    currentTarget = null;
    targetIndex = 0;
    lastAttackTime = 0;
    lastSwitchTime = 0;
}

@Override
public void onDisable() {
    targets.clear();
    currentTarget = null;
}

public String getDisplayInfo() {
    return targets.size() + " | " + String.format("%.1f", aps.get()) + " APS";
}