package com.mrfuzzihead.fuzziperipherals.content.glasses;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;

import com.mrfuzzihead.fuzziperipherals.api.glasses.ComputerBinding;
import com.mrfuzzihead.fuzziperipherals.api.glasses.TerminalId;

/**
 * Online-player source used to resolve the wearer of a fixed-Computer glasses terminal.
 *
 * <p>
 * Production reads the server player list. Game tests run on a dedicated server without a real player, so they
 * install a source that exposes the fake wearer; nothing else changes host behavior.
 * </p>
 */
public final class GlassesWearers {

    private static final Source SERVER = new Source() {

        @Override
        public List<EntityPlayerMP> online() {
            List<EntityPlayerMP> result = new ArrayList<>();
            MinecraftServer server = MinecraftServer.getServer();
            if (server == null || server.getConfigurationManager() == null) {
                return result;
            }
            for (Object object : server.getConfigurationManager().playerEntityList) {
                if (object instanceof EntityPlayerMP) {
                    result.add((EntityPlayerMP) object);
                }
            }
            return result;
        }
    };

    private static volatile Source source = SERVER;

    private GlassesWearers() {}

    public interface Source {

        List<EntityPlayerMP> online();
    }

    public static List<EntityPlayerMP> online() {
        Source current = source;
        List<EntityPlayerMP> players = current == null ? null : current.online();
        return players == null ? Collections.<EntityPlayerMP>emptyList() : players;
    }

    /** Test seam: game tests provide their fake wearer because it is not in the server player list. */
    public static void setSource(Source source) {
        GlassesWearers.source = source == null ? SERVER : source;
    }

    public static void reset() {
        source = SERVER;
    }

    static List<EntityPlayerMP> wearingTerminal(long terminalId) {
        List<EntityPlayerMP> result = new ArrayList<>();
        if (terminalId <= 0L) {
            return result;
        }
        for (EntityPlayerMP player : online()) {
            ItemStack worn = GlassesSlots.worn(player);
            if (worn != null && TerminalId.get(worn) == terminalId) {
                result.add(player);
            }
        }
        return result;
    }

    static List<EntityPlayerMP> wearingComputer(int computerId) {
        List<EntityPlayerMP> result = new ArrayList<>();
        for (EntityPlayerMP player : online()) {
            ItemStack worn = GlassesSlots.worn(player);
            if (worn != null && ComputerBinding.getComputerId(worn) == computerId) {
                result.add(player);
            }
        }
        return result;
    }
}
