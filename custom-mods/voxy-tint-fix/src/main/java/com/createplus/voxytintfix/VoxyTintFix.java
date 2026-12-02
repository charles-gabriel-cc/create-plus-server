package com.createplus.voxytintfix;

import java.lang.reflect.Field;
import java.util.Map;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fixes Voxy/Roxy block-tint crashes when entering or switching worlds:
 * 1. Resets Roxy's cached BlockColors IdMapper on client login/logout and client level load
 *    so NeoForge block-ID remapping cannot leave stale BlockColor mappings behind.
 * 2. CeriseneTintMixin guards Loconautics' CeriseneTint against BlockStates without CeriseneBlock.HEAT.
 */
@Mod(value = VoxyTintFix.MOD_ID, dist = Dist.CLIENT)
public final class VoxyTintFix {
    public static final String MOD_ID = "createplus_voxy_tint_fix";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static boolean loggedReflectionFailure;

    public VoxyTintFix() {
        NeoForge.EVENT_BUS.addListener(VoxyTintFix::onLoggingIn);
        NeoForge.EVENT_BUS.addListener(VoxyTintFix::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(VoxyTintFix::onLevelLoad);
    }

    private static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        clearRoxyColorMapperCache();
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clearRoxyColorMapperCache();
    }

    private static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel().isClientSide()) {
            clearRoxyColorMapperCache();
        }
    }

    private static void clearRoxyColorMapperCache() {
        try {
            Class<?> bridge = Class.forName("net.rasanovum.roxy.bridge.RoxyColorBridge");
            Field mappersField = bridge.getDeclaredField("MAPPERS");
            mappersField.setAccessible(true);
            Object value = mappersField.get(null);
            if (value instanceof Map<?, ?> mappers) {
                synchronized (mappers) {
                    mappers.clear();
                }
            }
        } catch (Throwable t) {
            if (!loggedReflectionFailure) {
                loggedReflectionFailure = true;
                LOGGER.debug("Could not clear RoxyColorBridge.MAPPERS cache", t);
            }
        }
    }
}
