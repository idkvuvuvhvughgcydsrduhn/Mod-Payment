package com.example.payalert;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PayAlertMod implements ClientModInitializer {

    // แก้ regex นี้ให้ตรงกับข้อความจริงของ W SMP
    // ตัวอย่าง: "Player123 paid you $1.2K"
    private static final Pattern PAY_PATTERN =
            Pattern.compile("^(\\S+) paid you \\$?([\\d.,]+)\\s*([KkMmBbTt]?)");

    @Override
    public void onInitializeClient() {
        PayOverlay.init();

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString();
            Matcher m = PAY_PATTERN.matcher(text);
            if (!m.find()) return;

            String name = m.group(1);
            double amount = parseAmount(m.group(2), m.group(3));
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
