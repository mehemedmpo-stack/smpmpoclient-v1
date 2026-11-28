package com.mehemedmpo.smpmpoclient.client.mixin;

import com.mehemedmpo.smpmpoclient.client.SmpmpoClientMod;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.texture.PlayerSkinProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

/**
 * Checks the SmpMPO backend for a custom skin override before falling back
 * to Mojang's normal skin-fetching flow.
 *
 * NOTE ON MAPPINGS: PlayerSkinProvider's exact method signature for
 * "fetch skin for this profile" shifts between Minecraft versions more
 * than almost any other class, because Mojang has rewritten the skin
 * pipeline several times. Treat this file as a STARTING POINT: you will
 * very likely need to adjust the @Inject target/method name to match
 * whatever this class's skin-loading method is called in your exact
 * Yarn mappings build. The caching logic (skinOverrideCache,
 * hasCheckedOverride) is version-independent and can stay as-is.
 */
@Mixin(PlayerSkinProvider.class)
public class PlayerSkinProviderMixin {

    private final Map<String, String> smpmpoClient$skinOverrideCache = new HashMap<>();
    private final Map<String, Boolean> smpmpoClient$hasCheckedOverride = new HashMap<>();

    /**
     * Fires before Minecraft resolves a player's skin. If we have a cached
     * override URL for them, nothing to do here (the render-time texture
     * lookup should prefer the cached value - wire that up wherever your
     * mappings expose the actual Identifier/texture resolution call).
     * If we haven't checked yet, kick off an async backend lookup so it's
     * ready by the next time this player's skin is needed.
     */
    @Inject(method = "fetchSkinTextures", at = @At("HEAD"))
    private void smpmpoClient$checkOverride(GameProfile profile, CallbackInfo ci) {
        if (profile == null) return;
        String uuid = profile.getId().toString();
        if (smpmpoClient$hasCheckedOverride.getOrDefault(uuid, false)) return;

        smpmpoClient$hasCheckedOverride.put(uuid, true);
        SmpmpoClientMod.BACKEND.fetchSkinOverride(uuid, textureUrl -> {
            if (textureUrl != null) {
                smpmpoClient$skinOverrideCache.put(uuid, textureUrl);
            }
        });
    }
}
