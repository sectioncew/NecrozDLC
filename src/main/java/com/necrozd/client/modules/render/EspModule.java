package com.necrozd.client.modules.render;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class EspModule extends Module {

    public static volatile boolean enabled = false;
    public static volatile boolean showPlayers = false;
    public static volatile boolean showMonsters = false;
    public static volatile boolean showAnimals = false;
    public static volatile float lineWidth = 1.5F;

    private final BooleanSetting players = add(new BooleanSetting(
            "players", "Players", "Игроки",
            "Highlight player entities.", "Подсвечивать игроков.", false));
    private final BooleanSetting monsters = add(new BooleanSetting(
            "monsters", "Monsters", "Монстры",
            "Highlight hostile mobs.", "Подсвечивать враждебных мобов.", true));
    private final BooleanSetting animals = add(new BooleanSetting(
            "animals", "Animals", "Животные",
            "Highlight passive mobs.", "Подсвечивать мирных мобов.", false));
    private final NumberSetting width = add(NumberSetting.ofDouble(
            "line_width", "Line width", "Толщина линии",
            "Thickness of the outline in pixels.",
            "Толщина контура в пикселях.",
            1.5, 0.5, 5.0, 0.1, "px"));

    public EspModule() {
        super("esp", "ESP", "ESP",
                "Draws wireframe boxes around entities. Singleplayer only.",
                "Рисует контуры вокруг сущностей. Только singleplayer.",
                ModuleCategory.RENDER, false);
    }

    @Override
    protected void onEnable() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && !client.isInSingleplayer()) {
            setEnabled(false);
            if (client.player != null) {
                client.player.sendMessage(
                        Text.literal("§c[NECROZDLC] ESP: singleplayer only"), false);
            }
            return;
        }
        sync();
    }

    @Override
    protected void onDisable() {
        enabled = false;
    }

    @Override
    public void onShutdown() {
        enabled = false;
    }

    private void sync() {
        enabled = true;
        showPlayers = players.get();
        showMonsters = monsters.get();
        showAnimals = animals.get();
        lineWidth = (float) width.get();
    }

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, Camera camera) {
        if (!enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;

        Vec3d camPos = camera.getPos();
        VertexConsumer lines = consumers.getBuffer(RenderLayer.getLines());

        for (Entity entity : client.world.getEntities()) {
            if (entity == null || entity == client.player || !entity.isAlive()) continue;

            int color = pickColor(entity);
            if (color == 0) continue;

            Box box = entity.getBoundingBox();
            double x1 = box.minX - camPos.x;
            double y1 = box.minY - camPos.y;
            double z1 = box.minZ - camPos.z;
            double x2 = box.maxX - camPos.x;
            double y2 = box.maxY - camPos.y;
            double z2 = box.maxZ - camPos.z;

            float r = ((color >> 16) & 0xFF) / 255.0F;
            float g = ((color >> 8) & 0xFF) / 255.0F;
            float b = (color & 0xFF) / 255.0F;
            float a = ((color >>> 24) & 0xFF) / 255.0F;
            if (a <= 0.0F) a = 1.0F;

            drawWireBox(matrices, lines, x1, y1, z1, x2, y2, z2, r, g, b, a);
        }
    }

    private static int pickColor(Entity entity) {
        if (entity instanceof PlayerEntity) return showPlayers ? 0xFFFF6B6B : 0;
        if (entity instanceof HostileEntity) return showMonsters ? 0xFFFF4D4D : 0;
        if (entity instanceof PassiveEntity) return showAnimals ? 0xFF4ADE80 : 0;
        if (entity instanceof LivingEntity) return showMonsters ? 0xFFFBBF24 : 0;
        return 0;
    }

    private static void drawWireBox(MatrixStack matrices, VertexConsumer lines,
                                    double x1, double y1, double z1,
                                    double x2, double y2, double z2,
                                    float r, float g, float b, float a) {
        MatrixStack.Entry entry = matrices.peek();
        line(entry, lines, x1, y1, z1, x2, y1, z1, r, g, b, a);
        line(entry, lines, x2, y1, z1, x2, y1, z2, r, g, b, a);
        line(entry, lines, x2, y1, z2, x1, y1, z2, r, g, b, a);
        line(entry, lines, x1, y1, z2, x1, y1, z1, r, g, b, a);

        line(entry, lines, x1, y2, z1, x2, y2, z1, r, g, b, a);
        line(entry, lines, x2, y2, z1, x2, y2, z2, r, g, b, a);
        line(entry, lines, x2, y2, z2, x1, y2, z2, r, g, b, a);
        line(entry, lines, x1, y2, z2, x1, y2, z1, r, g, b, a);

        line(entry, lines, x1, y1, z1, x1, y2, z1, r, g, b, a);
        line(entry, lines, x2, y1, z1, x2, y2, z1, r, g, b, a);
        line(entry, lines, x2, y1, z2, x2, y2, z2, r, g, b, a);
        line(entry, lines, x1, y1, z2, x1, y2, z2, r, g, b, a);
    }

    private static void line(MatrixStack.Entry entry, VertexConsumer lines,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             float r, float g, float b, float a) {
        float nx = (float) (x2 - x1);
        float ny = (float) (y2 - y1);
        float nz = (float) (z2 - z1);
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 0) {
            nx /= len;
            ny /= len;
            nz /= len;
        }
        lines.vertex(entry, (float) x1, (float) y1, (float) z1)
                .color(r, g, b, a)
                .normal(entry, nx, ny, nz);
        lines.vertex(entry, (float) x2, (float) y2, (float) z2)
                .color(r, g, b, a)
                .normal(entry, nx, ny, nz);
    }
}