package com.example.payalert;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PayAlertMod implements ClientModInitializer {

    // รูปแบบข้อความจริง: "You received $<จำนวนเงิน> from <ชื่อผู้เล่น>"
    // กลุ่ม 1 = ตัวเลข, กลุ่ม 2 = ตัวย่อ K/M/B/T (ถ้ามี), กลุ่ม 3 = ชื่อผู้เล่น
    private static final Pattern PAY_PATTERN =
            Pattern.compile("^You received \\$([\\d.,]+)\\s*([KkMmBbTt]?) from (\\w+)");

    @Override
    public void onInitializeClient() {
        PayOverlay.init();

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString();
            Matcher m = PAY_PATTERN.matcher(text);
            if (!m.find()) return;

            double amount = parseAmount(m.group(1), m.group(2));
            String name = m.group(3);
            if (amount > 0) PayOverlay.trigger(name, amount);
        });
    }

    static double parseAmount(String number, String suffix) {
        double base;
        try {
            base = Double.parseDouble(number.replace(",", ""));
        } catch (NumberFormatException e) {
            return -1;
        }
        return switch (suffix.toUpperCase()) {
            case "K" -> base * 1e3;
            case "M" -> base * 1e6;
            case "B" -> base * 1e9;
            case "T" -> base * 1e12;
            default -> base;
        };
    }
}
