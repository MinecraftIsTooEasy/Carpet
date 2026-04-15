package com.inf1nlty.carpet.mixin;

import com.inf1nlty.carpet.config.CarpetConfig;
import com.inf1nlty.carpet.util.ClientTickRateState;
import net.minecraft.FontRenderer;
import net.minecraft.Gui;
import net.minecraft.GuiIngame;
import net.minecraft.Minecraft;
import net.minecraft.ScaledResolution;
import net.minecraft.Translator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiIngame.class)
public abstract class GuiIngameTickHudMixin extends Gui {

    @Shadow @Final private Minecraft mc;

    @Inject(method = "renderGameOverlay", at = @At("RETURN"))
    private void carpet$renderTickHud(float partialTicks, boolean hasScreen, int mouseX, int mouseY, CallbackInfo ci) {
        if (!CarpetConfig.showTickHud.getBooleanValue()) return;
        if (this.mc == null || this.mc.thePlayer == null) return;
        if (hasScreen) return;

        boolean tpsDefault = ClientTickRateState.isServerTpsDefault();
        boolean speedDefault = ClientTickRateState.isTimerSpeedDefault();
        boolean autoSync = ClientTickRateState.isAutoSync();

        if (tpsDefault && speedDefault && !autoSync) return;

        ScaledResolution sr = new ScaledResolution(this.mc.gameSettings, this.mc.displayWidth, this.mc.displayHeight);
        int screenWidth = sr.getScaledWidth();
        int screenHeight = sr.getScaledHeight();

        FontRenderer font = this.mc.fontRenderer;

        int armorLeft = screenWidth / 2 - 91;
        int lineY = screenHeight - 49 - 10;
        int lineHeight = 10;

        if (autoSync) {
            String label = Translator.get("carpet.hud.sync.on");
            font.drawStringWithShadow(Translator.getFormatted("carpet.hud.sync", label), armorLeft, lineY, 0x55FF55);
            lineY -= lineHeight;
        }
        if (!speedDefault) {
            font.drawStringWithShadow(
                    Translator.getFormatted("carpet.hud.clientspeed", ClientTickRateState.getTimerSpeed()),
                    armorLeft, lineY, 0xFFFF55);
            lineY -= lineHeight;
        }
        if (!tpsDefault) {
            font.drawStringWithShadow(
                    Translator.getFormatted("carpet.hud.servertps", ClientTickRateState.getServerTps()),
                    armorLeft, lineY, 0xFFFFFF);
        }
    }
}
