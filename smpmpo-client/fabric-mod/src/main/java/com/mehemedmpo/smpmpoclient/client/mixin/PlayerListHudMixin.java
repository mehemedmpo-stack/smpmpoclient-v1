package com.mehemedmpo.smpmpoclient.client.mixin;

import com.mehemedmpo.smpmpoclient.client.SmpmpoClientMod;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Appends a small "[SmpMPO]" tag after a player's name in the tab list
 * (press Tab in-game) if the backend says they're currently running
 * SmpMPO Client too.
 *
 * NOTE ON MAPPINGS: this targets PlayerListHud's internal name-building
 * method, which Yarn occasionally renames between Minecraft versions.
 * If this mixin fails to apply after a Minecraft/mappings update, open
 * PlayerListHud in a decompiled-source viewer (or the Fabric mappings
 * browser) and find the method that formats a tab-list row's display
 * name, then update the target selector below to match.
 */
@Mixin(PlayerListHud.class)
public class PlayerListHudMixin {

    @ModifyVariable(method = "getPlayerName", at = @At("RETURN"))
    private Text smpmpoClient$appendTag(Text original, PlayerListEntry entry) {
        GameProfile profile = entry.getProfile();
        if (profile == null) return original;

        if (SmpmpoClientMod.BACKEND.isUsingSmpmpoClient(profile.getId().toString())) {
            return original.copy().append(Text.literal(" §b[SmpMPO]"));
        }
        return original;
    }
}
