package com.example.autoclicker.mixin;

import com.example.autoclicker.AutoClicker;
import com.example.autoclicker.AutoClickerClient;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void autoclicker$onAttack(CallbackInfo ci) {
        AutoClicker ac = AutoClickerClient.INSTANCE;
        if (ac == null) return;
        MinecraftClient client = (MinecraftClient) (Object) this;

        if (AutoClicker.isInternalCall()) {
            if (!ac.canAttack(client)) { ci.cancel(); return; }
            if (!ac.onlyFullCooldown) client.attackCooldown = 0;
            return;
        }

        if (!ac.enabled) return;
        if (client.player == null) return;
        if (client.currentScreen != null) return;
        if (!client.options.attackKey.isPressed()) return;
        ci.cancel();
    }
}
