package com.example.autoclicker;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class SettingsScreen extends Screen {
    private final Screen parent;

    public SettingsScreen(Screen parent) {
        super(Text.translatable("autoclicker.screen.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        AutoClicker ac = AutoClickerClient.INSTANCE;
        int bw = 220, bh = 20;
        int x = width / 2 - bw / 2;
        int y = height / 2 - 80;

        addDrawableChild(makeToggle("autoclicker.option.attackPassive", x, y, bw, bh,
            () -> ac.attackPassive, v -> ac.attackPassive = v));
        y += 24;
        addDrawableChild(makeToggle("autoclicker.option.attackAllies", x, y, bw, bh,
            () -> ac.attackAllies, v -> ac.attackAllies = v));
        y += 24;
        addDrawableChild(makeToggle("autoclicker.option.attackHostile", x, y, bw, bh,
            () -> ac.attackHostile, v -> ac.attackHostile = v));
        y += 24;
        addDrawableChild(makeToggle("autoclicker.option.onlyFullCooldown", x, y, bw, bh,
            () -> ac.onlyFullCooldown, v -> ac.onlyFullCooldown = v));
        y += 40;

        addDrawableChild(ButtonWidget.builder(
            Text.translatable("autoclicker.button.done"), b -> close())
            .dimensions(width / 2 - 100, y, 200, 20).build());
    }

    private ButtonWidget makeToggle(String key, int x, int y, int w, int h,
                                    Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return ButtonWidget.builder(buildLabel(key, getter.get()), b -> {
            setter.accept(!getter.get());
            b.setMessage(buildLabel(key, getter.get()));
        }).dimensions(x, y, w, h).build();
    }

    private MutableText buildLabel(String key, boolean v) {
        return Text.translatable(key).append(": ")
            .append(Text.translatable(v ? "autoclicker.option.on" : "autoclicker.option.off"));
    }

    @Override
    public void close() {
        AutoClickerClient.INSTANCE.saveConfig();
        if (client != null) client.setScreen(parent);
    }
}
