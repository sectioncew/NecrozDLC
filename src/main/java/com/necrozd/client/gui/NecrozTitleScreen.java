package com.necrozd.client.gui;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.Lang;
import com.necrozd.client.security.IntegrityVerifier;
import com.necrozd.client.util.Snowfall;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.util.Util;

/** Graphite New Year menu. Vanilla buttons and navigation are inherited untouched. */
public final class NecrozTitleScreen extends TitleScreen {

    private final Snowfall snow = new Snowfall();
    private final float[] starX = new float[72];
    private final float[] starY = new float[72];
    private final float[] starPhase = new float[72];

    private long lastFrameMs;
    private float time;
    private boolean backgroundDrawn;
    private boolean eyeClosed;

    public NecrozTitleScreen() {
        super();
        this.lastFrameMs = Util.getMeasuringTimeMs();
        java.util.Random random = new java.util.Random(20270101L);
        for (int i = 0; i < starX.length; i++) {
            starX[i] = random.nextFloat();
            starY[i] = random.nextFloat() * 0.6F;
            starPhase[i] = random.nextFloat() * 6.2831853F;
        }
    }

    @Override
    protected void init() {
        super.init();
        if (!eyeClosed) {
            eyeClosed = true;
            StartupEye.INSTANCE.beginClose();
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        backgroundDrawn = false;
        drawScene(context, mouseX, mouseY);
        super.render(context, mouseX, mouseY, delta);
        drawWordmark(context);
        drawCenterWatermark(context);
        drawOverlay(context, mouseX, mouseY);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (!backgroundDrawn) {
            drawScene(context, mouseX, mouseY);
        }
    }

    @Override
    protected void renderPanoramaBackground(DrawContext context, float delta) {
        // Panorama is not used by this menu.
    }

    private void drawScene(DrawContext context, int mouseX, int mouseY) {
        backgroundDrawn = true;
        long now = Util.getMeasuringTimeMs();
        float step = Math.min(0.05F, Math.max(0.0F, (now - lastFrameMs) / 1000.0F));
        lastFrameMs = now;
        time += step;

        context.fill(0, 0, width, height, Palette.VOID);
        context.fillGradient(0, 0, width, height, Palette.BG_TOP, Palette.BG_BOTTOM);

        // Cold aurora, barely tinted with the client identity.
        for (int band = 0; band < 3; band++) {
            int baseY = 16 + band * 11;
            int color = Palette.mix(Palette.gray(70), Palette.accent(band / 2.0F), 0.22F);
            for (int x = 0; x < width; x += 2) {
                int wave = (int) Math.round(Math.sin(x * 0.03F + time * (0.4F + band * 0.18F)) * (5 + band * 3));
                int y = baseY + wave;
                context.fill(x, y, x + 2, y + 9 - band * 2, Palette.alpha(color, 14 - band * 3));
            }
        }

        for (int i = 0; i < starX.length; i++) {
            int x = Math.round(starX[i] * width);
            int y = Math.round(starY[i] * height);
            float twinkle = (float) Math.sin(time * 1.5F + starPhase[i]) * 0.5F + 0.5F;
            context.fill(x, y, x + 1, y + 1, Palette.alpha(Palette.SILVER, Math.round(40 + 120 * twinkle)));
        }

        int horizon = height - 22;
        context.fillGradient(0, horizon - 44, width, height,
                Palette.alpha(Palette.gray(60), 0), Palette.alpha(Palette.gray(60), 22));
        RenderUtil.roundRect(context, -30, horizon + 6, width / 2 + 70, 70, 30, Palette.gray(12));
        RenderUtil.roundRect(context, width / 2 - 40, horizon + 12, width / 2 + 80, 70, 30, Palette.gray(9));
        context.fill(0, horizon + 6, width, horizon + 7, Palette.alpha(Palette.SILVER, 14));

        drawLightStrip(context, now);
        StartupEye.INSTANCE.renderMenu(context, width - 44, 32, 38, mouseX, mouseY);

        int vignette = Palette.alpha(Palette.gray(70), 12);
        context.fill(0, 0, width, 2, vignette);
        context.fill(0, height - 2, width, height, vignette);
        context.fill(0, 0, 2, height, vignette);
        context.fill(width - 2, 0, width, height, vignette);
    }

    private void drawLightStrip(DrawContext context, long now) {
        int spacing = 15;
        int count = width / spacing + 1;
        context.fill(0, 4, width, 5, Palette.alpha(Palette.BORDER, 220));
        for (int i = 0; i < count; i++) {
            int x = i * spacing + 4;
            int y = 6 + Math.round((float) Math.sin(i * 0.55F) * 2.0F);
            float wave = (float) Math.sin(now / 420.0F + i * 0.65F) * 0.5F + 0.5F;
            int color = i % 7 == 0 ? Palette.accent((i % 14) / 14.0F) : Palette.SILVER;
            context.fill(x - 1, y - 1, x + 3, y + 3, Palette.alpha(color, Math.round(25 + 45 * wave)));
            context.fill(x, y, x + 2, y + 2, Palette.alpha(color, Math.round(120 + 110 * wave)));
        }
    }

    private void drawWordmark(DrawContext context) {
        int plateWidth = 252;
        int plateHeight = 46;
        int plateX = (width - plateWidth) / 2;
        int plateY = 22;

        RenderUtil.roundRect(context, plateX, plateY, plateWidth, plateHeight, 8, Palette.PLATE);
        RenderUtil.roundBorder(context, plateX, plateY, plateWidth, plateHeight, 8, Palette.BORDER_HI);
        RenderUtil.roundGradient(context, plateX + 1, plateY + 1, plateWidth - 2, 1, 0,
                Palette.alpha(Palette.ACCENT_A, 170), Palette.alpha(Palette.ACCENT_B, 170));

        String word = "NECROZDLC";
        float scale = 3.0F;
        int textWidth = Math.round(RenderUtil.width(word) * scale);
        int textX = plateX + (plateWidth - textWidth) / 2;
        int textY = plateY + 9;

        context.getMatrices().push();
        context.getMatrices().translate(textX, textY, 0.0D);
        context.getMatrices().scale(scale, scale, 1.0F);
        int length = word.length();
        int cursor = 0;
        for (int i = 0; i < length; i++) {
            String letter = String.valueOf(word.charAt(i));
            int color = Palette.mix(Palette.SILVER, Palette.gray(140),
                    length <= 1 ? 0.0F : i / (float) (length - 1));
            context.drawText(RenderUtil.font(), letter, cursor, 0, color, false);
            cursor += RenderUtil.width(letter);
        }
        context.getMatrices().pop();

        String subtitle = Lang.get("CLIENT  •  MINECRAFT 1.21.4", "КЛИЕНТ  •  MINECRAFT 1.21.4");
        RenderUtil.text(context, subtitle, plateX + (plateWidth - RenderUtil.width(subtitle)) / 2,
                plateY + plateHeight - 11, Palette.TEXT_FAINT, false);
    }

    private void drawCenterWatermark(DrawContext context) {
        int buttonY = height / 4 + 48;
        int panelWidth = 158;
        int panelHeight = 16;
        int x = (width - panelWidth) / 2;
        int y = buttonY - panelHeight - 5;

        RenderUtil.roundRect(context, x, y, panelWidth, panelHeight, 6, Palette.PLATE);
        RenderUtil.roundBorder(context, x, y, panelWidth, panelHeight, 6, Palette.BORDER);
        RenderUtil.roundGradient(context, x + 2, y + panelHeight - 2, panelWidth - 4, 1, 0,
                Palette.alpha(Palette.ACCENT_A, 150), Palette.alpha(Palette.ACCENT_B, 150));

        RenderUtil.text(context, "NECROZDLC", x + 8, y + 4, Palette.TEXT, false);
        String version = "v" + NecrozDLCClient.getVersion();
        RenderUtil.text(context, version, x + 8 + RenderUtil.width("NECROZDLC") + 5, y + 4, Palette.TEXT_DIM, false);

        int dotColor = switch (IntegrityVerifier.status()) {
            case OFFICIAL -> Palette.GOOD;
            case MODIFIED -> Palette.BAD;
            case UNSIGNED -> Palette.WARN;
            default -> Palette.TEXT_FAINT;
        };
        int dotX = x + panelWidth - 11;
        context.fill(dotX, y + 6, dotX + 4, y + 10, Palette.alpha(dotColor, 60));
        context.fill(dotX + 1, y + 7, dotX + 3, y + 9, dotColor);
    }

    private void drawOverlay(DrawContext context, int mouseX, int mouseY) {
        snow.render(context, width, height, 1.0F / 60.0F);

        int panelWidth = 170;
        int panelHeight = 26;
        int panelX = 6;
        int panelY = height - panelHeight - 6;
        RenderUtil.roundRect(context, panelX, panelY, panelWidth, panelHeight, 6, Palette.PLATE);
        RenderUtil.roundBorder(context, panelX, panelY, panelWidth, panelHeight, 6, Palette.BORDER);

        IntegrityVerifier.Status status = IntegrityVerifier.status();
        String badge;
        int badgeColor;
        switch (status) {
            case OFFICIAL -> {
                badge = Lang.get("OFFICIAL BUILD", "ОРИГИНАЛ");
                badgeColor = Palette.GOOD;
            }
            case MODIFIED -> {
                badge = Lang.get("MODIFIED BUILD", "ИЗМЕНЁН");
                badgeColor = Palette.BAD;
            }
            case DEV -> {
                badge = Lang.get("DEV BUILD", "DEV-СБОРКА");
                badgeColor = Palette.TEXT_DIM;
            }
            case UNSIGNED -> {
                badge = Lang.get("UNSIGNED", "БЕЗ ПОДПИСИ");
                badgeColor = Palette.WARN;
            }
            default -> {
                badge = Lang.get("UNKNOWN", "НЕИЗВЕСТНО");
                badgeColor = Palette.TEXT_FAINT;
            }
        }
        context.fill(panelX + 7, panelY + 5, panelX + 9, panelY + 12, badgeColor);
        RenderUtil.text(context, badge, panelX + 12, panelY + 4, badgeColor, false);
        String fingerprint = IntegrityVerifier.shortFingerprint();
        if (!fingerprint.isEmpty()) {
            RenderUtil.text(context, fingerprint, panelX + 12, panelY + 14, Palette.TEXT_FAINT, false);
        }

        String year = "2027";
        RenderUtil.text(context, year, width - RenderUtil.width(year) - 10, height - 30, Palette.SILVER, false);
        String greeting = Lang.get("Happy New Year", "С Новым годом");
        RenderUtil.text(context, greeting, width - RenderUtil.width(greeting) - 10, height - 20,
                Palette.TEXT_FAINT, false);

        if (RenderUtil.inside(mouseX, mouseY, panelX, panelY, panelWidth, panelHeight)) {
            String full = IntegrityVerifier.fingerprint();
            String detail = IntegrityVerifier.detail();
            int tipWidth = Math.max(RenderUtil.width(full), RenderUtil.width(detail)) + 12;
            int tipY = panelY - 24;
            RenderUtil.roundRect(context, panelX, tipY, tipWidth, 22, 5, Palette.PLATE);
            RenderUtil.roundBorder(context, panelX, tipY, tipWidth, 22, 5, Palette.BORDER_HI);
            RenderUtil.text(context, full.isEmpty() ? "SHA-256 unavailable" : full,
                    panelX + 6, tipY + 3, Palette.TEXT, false);
            RenderUtil.text(context, detail, panelX + 6, tipY + 12, Palette.TEXT_FAINT, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (RenderUtil.inside(mouseX, mouseY, width - 64, 12, 40, 40)) {
            if (StartupEye.INSTANCE.openness() < 0.5F) {
                StartupEye.INSTANCE.wake();
            } else {
                StartupEye.INSTANCE.beginClose();
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
