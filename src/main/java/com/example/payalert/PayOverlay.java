package com.example.payalert;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public class PayOverlay {

    private record Alert(String name, double amount, long startMs) {}
    private static final List<Alert> alerts = new ArrayList<>();

    // ระดับ: 0 เล็ก, 1 กลาง, 2 ใหญ่, 3 ระเบิด (1B ขึ้นไป)
    static int tierOf(double amount) {
        if (amount >= 1e9) return 3;
        if (amount >= 1e8) return 2;
        if (amount >= 1e6) return 1;
        return 0;
    }

    static int durationOf(int tier) {
        return switch (tier) {
            case 3 -> 4000;
            case 2 -> 3000;
            case 1 -> 2500;
            default -> 1800;
        };
    }

    public static void init() {
        HudRenderCallback.EVENT.register(PayOverlay::render);
    }

    public static void trigger(String name, double amount) {
        synchronized (alerts) {
            alerts.add(new Alert(name, amount, System.currentTimeMillis()));
        }
    }

    private static void render(DrawContext ctx, net.minecraft.client.render.RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.textRenderer == null) return;

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        long now = System.currentTimeMillis();

        synchronized (alerts) {
            alerts.removeIf(a -> now - a.startMs() > durationOf(tierOf(a.amount())));
            for (Alert a : alerts) {
                int tier = tierOf(a.amount());
                long age = now - a.startMs();
                float t = age / (float) durationOf(tier);
                int alpha = (int) (255 * Math.max(0f, 1f - t));
                if (alpha <= 0) continue;
                int color = (alpha << 24) | 0xFFD700; // ทอง

                String label = a.name() + " ได้รับ " + formatAmount(a.amount());
                int cx = w / 2;
                int cy = h / 3;

                if (tier == 3) {
                    // แฟลชเต็มจอช่วงต้น
                    if (age < 250) {
                        int flash = (int) (180 * (1 - age / 250f));
                        ctx.fill(0, 0, w, h, (flash << 24) | 0xFFFFFF);
                    }
                    // วงแหวนขยายจากกลางจอ
                    int r = (int) (age / 4000f * Math.max(w, h));
                    ctx.fill(cx - r, cy - 2, cx + r, cy + 2, (alpha << 24) | 0xFF6600);
                    ctx.fill(cx - 2, cy - r, cx + 2, cy + r, (alpha << 24) | 0xFF6600);
                }

                float scale = tier >= 2 ? 2.0f + (tier == 3 ? 1.0f * (1 - t) : 0) : 1.0f;
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate(cx, cy);
                ctx.getMatrices().scale(scale, scale);
                ctx.drawCenteredTextWithShadow(mc.textRenderer, label, 0, 0, color);
                ctx.getMatrices().popMatrix();
            }
        }
    }

    static String formatAmount(double v) {
        if (v >= 1e12) return String.format("%.1fT", v / 1e12);
        if (v >= 1e9) return String.format("%.1fB", v / 1e9);
        if (v >= 1e6) return String.format("%.1fM", v / 1e6);
        if (v >= 1e3) return String.format("%.1fK", v / 1e3);
        return String.format("%.0f", v);
    }
}
