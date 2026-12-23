package com.mrfuzzihead.fuzziperipherals.core.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.EnumChatFormatting;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.bootstrap.IModule;
import com.mrfuzzihead.fuzziperipherals.bootstrap.ModuleRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.AdapterRegistry;
import com.mrfuzzihead.fuzziperipherals.core.adapter.ComposedAdapter;
import com.mrfuzzihead.fuzziperipherals.core.doc.DocRegistry;
import com.mrfuzzihead.fuzziperipherals.core.selftest.Selftest;

/**
 * {@code /fuzziperipherals modules|config|dump|docs}. The first two are the Phase 1 diagnostic surface; dump and docs
 * exist so docs drift is caught before a release.
 */
public final class CommandFuzziPeripherals extends CommandBase {

    private static final String PREFIX = EnumChatFormatting.GOLD + "[FuzziPeripherals] " + EnumChatFormatting.RESET;

    @Override
    public String getCommandName() {
        return "fuzziperipherals";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/fuzziperipherals <modules|config|dump|docs|selftest>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return Config.commandsRequireOp ? 2 : 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase();
        switch (sub) {
            case "modules":
                modules(sender);
                break;
            case "config":
                config(sender);
                break;
            case "dump":
                dump(sender);
                break;
            case "docs":
                docs(sender, args.length > 1 ? args[1] : null);
                break;
            case "selftest":
                selftest(sender);
                break;
            default:
                sender.addChatMessage(new net.minecraft.util.ChatComponentText(PREFIX + getCommandUsage(sender)));
        }
    }

    private void modules(ICommandSender sender) {
        sender.addChatMessage(new net.minecraft.util.ChatComponentText(PREFIX + "modules:"));
        for (IModule module : ModuleRegistry.getModules()) {
            boolean loaded = ModuleRegistry.isLoaded(module.getId());
            String state = loaded ? EnumChatFormatting.GREEN + "loaded" : EnumChatFormatting.RED + "disabled";
            String detail = module.getStatusDetail();
            sender.addChatMessage(
                new net.minecraft.util.ChatComponentText(
                    "  " + module.getId()
                        + " ("
                        + module.getClass()
                            .getSimpleName()
                        + "): "
                        + state
                        + (detail == null || detail.trim()
                            .isEmpty() ? "" : " - " + detail.trim())));
        }
    }

    private void config(ICommandSender sender) {
        sender.addChatMessage(new net.minecraft.util.ChatComponentText(PREFIX + "config:"));
        line(sender, "core.enabled", Config.coreEnabled);
        line(sender, "core.adapters", Config.adaptersEnabled);
        line(sender, "core.docs", Config.docsEnabled);
        line(sender, "core.verboseAdapterLog", Config.verboseAdapterLog);
        line(sender, "debug.enabled", Config.debugEnabled);
        line(sender, "debug.commandsRequireOp", Config.commandsRequireOp);
        line(sender, "migration.postea", Config.posteaMigrationEnabled);
        line(sender, "migration.verbose", Config.posteaMigrationVerboseLog);
    }

    private void line(ICommandSender sender, String key, boolean value) {
        sender.addChatMessage(new net.minecraft.util.ChatComponentText("  " + key + " = " + value));
    }

    private void dump(ICommandSender sender) {
        sender.addChatMessage(
            new net.minecraft.util.ChatComponentText(
                PREFIX + "adapters ("
                    + AdapterRegistry.getRegisteredAdapters()
                        .size()
                    + "):"));
        for (Class<?> target : AdapterRegistry.getTargetClasses()) {
            List<ComposedAdapter> adapters = AdapterRegistry.adaptersFor(target);
            for (ComposedAdapter adapter : adapters) {
                sender.addChatMessage(
                    new net.minecraft.util.ChatComponentText(
                        "  " + adapter.getSourceId()
                            + " -> "
                            + target.getName()
                            + " as "
                            + adapter.getType()
                            + " ["
                            + String.join(
                                ", ",
                                adapter.getMethods()
                                    .getNames())
                            + "]"));
            }
        }
    }

    private void selftest(ICommandSender sender) {
        if (!(sender.getEntityWorld() instanceof net.minecraft.world.WorldServer)) {
            sender.addChatMessage(
                new net.minecraft.util.ChatComponentText(PREFIX + "selftest needs a loaded server world"));
            return;
        }
        Selftest.atSpawn((net.minecraft.world.WorldServer) sender.getEntityWorld(), sender);
    }

    private void docs(ICommandSender sender, String filter) {
        boolean found = false;
        for (Class<?> target : AdapterRegistry.getTargetClasses()) {
            for (ComposedAdapter adapter : AdapterRegistry.adaptersFor(target)) {
                if (filter != null && !adapter.getType()
                    .equalsIgnoreCase(filter)
                    && !adapter.getSourceId()
                        .equalsIgnoreCase(filter)) {
                    continue;
                }
                found = true;
                for (String line : DocRegistry.toLines(adapter.getType(), adapter.getDocs())) {
                    sender.addChatMessage(new net.minecraft.util.ChatComponentText(line));
                }
            }
        }
        if (!found) {
            sender.addChatMessage(
                new net.minecraft.util.ChatComponentText(
                    PREFIX + "no docs; register an adapter or pass a known type/source id"));
        }
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "modules", "config", "dump", "docs", "selftest");
        }
        if (args.length == 2 && "docs".equalsIgnoreCase(args[0])) {
            List<String> types = new ArrayList<>();
            for (Class<?> target : AdapterRegistry.getTargetClasses()) {
                for (ComposedAdapter adapter : AdapterRegistry.adaptersFor(target)) {
                    types.add(adapter.getType());
                    types.add(adapter.getSourceId());
                }
            }
            return getListOfStringsMatchingLastWord(args, types.toArray(new String[0]));
        }
        return Arrays.asList(new String[0]);
    }
}
