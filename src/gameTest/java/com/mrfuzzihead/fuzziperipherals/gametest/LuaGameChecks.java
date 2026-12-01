package com.mrfuzzihead.fuzziperipherals.gametest;

import java.nio.charset.StandardCharsets;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;

import dan200.computercraft.core.filesystem.FileSystem;
import dan200.computercraft.core.filesystem.IMountedFileNormal;
import dan200.computercraft.shared.computer.core.ServerComputer;

/**
 * A real Lua test. It writes a startup script to a booted ComputerCraft computer, reboots it, and reads the result the
 * script wrote to disk. That exercises the Lua method table, {@code peripheral.wrap}, the adapter dispatch and the
 * async {@code MethodResult} path, none of which a direct Java {@code callMethod} test covers.
 */
final class LuaGameChecks {

    private static final String RESULT_FILE = "/fuzzi_lua_result";
    private static final String STARTUP_FILE = "/startup.lua";

    private LuaGameChecks() {}

    static void prepareFurnace(TileEntityFurnace furnace) {
        // Give the furnace a real smelting job, then keep the fuel/progress fields observably active.
        furnace.setInventorySlotContents(0, new ItemStack(Blocks.cobblestone, 8));
        furnace.setInventorySlotContents(1, new ItemStack(Items.coal, 8));
        furnace.furnaceBurnTime = 400;
        furnace.currentItemBurnTime = 400;
        furnace.furnaceCookTime = 100;
        furnace.markDirty();
    }

    static void run(ServerComputer computer, long timeoutMillis) {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        FileSystem fileSystem = waitForFileSystem(computer, deadline);
        GameTestChecks.check("Lua test computer has a filesystem", fileSystem != null);
        if (fileSystem == null) {
            return;
        }

        try {
            writeStartup(fileSystem);
        } catch (Exception e) {
            GameTestChecks.check("Lua test can write a startup script", false);
            System.out.println(GameTestMod.PREFIX + " FAIL writing startup: " + e);
            return;
        }

        // Reboot so the startup script runs from a clean shell boot.
        computer.reboot();

        FileSystem afterReboot = waitForFileSystem(computer, deadline);
        GameTestChecks.check("Lua test computer rebooted with a filesystem", afterReboot != null);
        if (afterReboot == null) {
            return;
        }

        String result = waitForResult(afterReboot, deadline);
        GameTestChecks.check("Lua startup script produced a result", result != null);
        if (result == null) {
            System.out.println(GameTestMod.PREFIX + " FAIL no Lua result after " + timeoutMillis + "ms");
            return;
        }

        GameTestChecks.check("Lua found a machine peripheral", result.contains("have=machine"));
        GameTestChecks.check("Lua machine type is vanilla_furnace", result.contains("machineType=vanilla_furnace"));
        GameTestChecks.check("Lua furnace isRunning is true", result.contains("running=true"));
        GameTestChecks.check("Lua furnace progress is non-zero", !result.contains("progress=0"));
        System.out.println(GameTestMod.PREFIX + " Lua result: " + result.replace('\n', ' '));
    }

    private static FileSystem waitForFileSystem(ServerComputer computer, long deadline) {
        while (System.currentTimeMillis() < deadline) {
            FileSystem fileSystem = computer.getAPIEnvironment()
                .getFileSystem();
            if (fileSystem != null) {
                return fileSystem;
            }
            sleep(100);
        }
        return null;
    }

    private static void writeStartup(FileSystem fileSystem) throws Exception {
        String script = "local name\n" + "for _, n in ipairs(peripheral.getNames()) do\n"
            + "  if peripheral.hasType(n, \"machine\") then name = n end\n"
            + "end\n"
            + "local out = fs.open(\""
            + RESULT_FILE
            + "\", \"w\")\n"
            + "if not name then\n"
            + "  out.write(\"have=missing\\n\")\n"
            + "else\n"
            + "  local p = peripheral.wrap(name)\n"
            + "  out.write(\"have=machine\\n\")\n"
            + "  out.write(\"machineType=\" .. tostring(p.getMachineType()) .. \"\\n\")\n"
            + "  out.write(\"running=\" .. tostring(p.isRunning()) .. \"\\n\")\n"
            + "  out.write(\"progress=\" .. tostring(p.getProgress()) .. \"\\n\")\n"
            + "end\n"
            + "out.close()\n";

        IMountedFileNormal file = fileSystem.openForWrite(STARTUP_FILE, false);
        if (file == null) {
            throw new IllegalStateException("Could not open " + STARTUP_FILE);
        }
        byte[] data = script.getBytes(StandardCharsets.UTF_8);
        file.write(data, 0, data.length, false);
        file.flush();
        file.close();
    }

    private static String waitForResult(FileSystem fileSystem, long deadline) {
        while (System.currentTimeMillis() < deadline) {
            try {
                if (fileSystem.exists(RESULT_FILE)) {
                    IMountedFileNormal file = fileSystem.openForRead(RESULT_FILE);
                    if (file != null) {
                        byte[] data = file.readAll();
                        file.close();
                        if (data != null && data.length > 0) {
                            String result = new String(data, StandardCharsets.UTF_8);
                            if (result.contains("running=")) {
                                return result;
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
                // The filesystem/computer may be between reboots; retry until the deadline.
            }
            sleep(100);
        }
        return null;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread()
                .interrupt();
        }
    }
}
