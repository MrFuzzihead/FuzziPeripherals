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
    private static final String TOOL_RESULT_FILE = "/tool_lua_result";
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
        GameTestChecks.check("Lua startup script produced a complete result", result != null);
        if (result == null) {
            System.out.println(GameTestMod.PREFIX + " FAIL no complete Lua result after " + timeoutMillis + "ms");
            return;
        }

        int progress = intValue(result, "progress=");
        int burnTime = intValue(result, "burnTime=");
        GameTestChecks.check("Lua machine call succeeded", result.contains("ok=true"));
        GameTestChecks.check("Lua found a machine peripheral", result.contains("have=machine"));
        GameTestChecks.check("Lua machine type is vanilla_furnace", result.contains("machineType=vanilla_furnace"));
        GameTestChecks.check("Lua furnace isRunning is true", result.contains("running=true"));
        GameTestChecks.check("Lua furnace progress is non-zero", progress > 0);
        GameTestChecks
            .check("Lua furnace class is vanilla", result.contains("class=net.minecraft.tileentity.TileEntityFurnace"));
        GameTestChecks.check("Lua furnace has burn time", burnTime > 0);
        GameTestChecks.check("Lua sensor type is sensor", result.contains("sensorType=sensor"));
        GameTestChecks.check("Lua sensor has the playerSensor alias", result.contains("sensorAlias=true"));
        GameTestChecks.check("Lua sensor range is readable", result.contains("sensorRange=5"));
        GameTestChecks.check("Lua sensor getEntityIds returns a table", result.contains("sensorMobIds="));
        GameTestChecks.check("Lua sensor sonicScan returns blocks", !result.contains("sensorScan=0"));
        GameTestChecks.check("Lua sensor entity types start with mob", result.contains("sensorHasMob=mob"));
        GameTestChecks.check(
            "Lua environment sensor type is environment_sensor",
            result.contains("environmentType=environment_sensor"));
        GameTestChecks.check("Lua environment sensor has a biome", result.contains("environmentBiome="));
        GameTestChecks.check("Lua environment sensor has weather", result.contains("environmentWeather="));
        GameTestChecks.check("Lua environment sensor has a dimension", result.contains("environmentDimension=0"));
        GameTestChecks.check("Lua /fuzzip README is mounted", result.contains("fuzzipReadme=true"));
        GameTestChecks.check("Lua /fuzzip docs program is mounted", result.contains("fuzzipDocs=true"));
        GameTestChecks.check("Lua /fuzzip multiperipheral is mounted", result.contains("fuzzipMulti=true"));
        GameTestChecks.check("Lua multiperipheral loads", result.contains("fuzzipMultiLoad=true"));
        GameTestChecks.check("Lua multiperipheral dispatches", result.contains("fuzzipMultiResults="));

        GameTestChecks.check("Lua multiperipheral safe mode", result.contains("fuzzipMultiSafe=true"));
        GameTestChecks.check("Lua docs program runs with no arguments", result.contains("fuzzipDocsNoArg=true"));
        GameTestChecks.check("Lua docs program runs with a side argument", result.contains("fuzzipDocsRun=true"));
        GameTestChecks
            .check("Lua neural example resolves and runs with arguments", result.contains("fuzzipNeuralRun=true"));
        GameTestChecks.check(
            "Lua shell.run resolves neural example with arguments",
            result.contains("fuzzipNeuralShellRun=true"));
        GameTestChecks.check(
            "Lua shell line resolves neural example with arguments",
            result.contains("fuzzipNeuralShellLine=true"));
        GameTestChecks.check("Lua neural example loads", result.contains("fuzzipNeuralLoad=true"));
        GameTestChecks.check("Lua neural example chunk runs", result.contains("fuzzipNeuralDofile=true"));
        GameTestChecks
            .check("Lua neural modules example is mounted", result.contains("fuzzipNeuralModulesExists=true"));
        GameTestChecks.check(
            "Lua neural modules example loads without neural API",
            result.contains("fuzzipNeuralModulesLoad=true"));
        GameTestChecks
            .check("Lua neural kinetic example is mounted", result.contains("fuzzipNeuralKineticExists=true"));
        GameTestChecks.check(
            "Lua neural kinetic example loads without neural API",
            result.contains("fuzzipNeuralKineticLoad=true"));
        GameTestChecks.check("Lua neural bay example is mounted", result.contains("fuzzipNeuralBayExists=true"));
        GameTestChecks
            .check("Lua neural bay example loads without neural API", result.contains("fuzzipNeuralBayLoad=true"));
        GameTestChecks.check("Lua neural mob example is mounted", result.contains("fuzzipNeuralMobExists=true"));
        GameTestChecks
            .check("Lua neural mob example loads without neural API", result.contains("fuzzipNeuralMobLoad=true"));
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
        String[] lines = new String[] { "local name", "for _, n in ipairs(peripheral.getNames()) do",
            "  if peripheral.hasType(n, \"machine\") then name = n end", "end", "local sensorName",
            "for _, n in ipairs(peripheral.getNames()) do",
            "  if peripheral.hasType(n, \"sensor\") then sensorName = n end", "end",
            "local out = fs.open(\"" + RESULT_FILE + "\", \"w\")", "out.write(\"run=2\\n\")",
            "out.write(\"fuzzipReadme=\" .. tostring(fs.exists(\"/fuzzip/README\")) .. \"\\n\")",
            "out.write(\"fuzzipDocs=\" .. tostring(fs.exists(\"/fuzzip/docs\")) .. \"\\n\")",
            "out.write(\"fuzzipMulti=\" .. tostring(fs.exists(\"/fuzzip/multiperipheral\")) .. \"\\n\")",
            "if not name then", "  out.write(\"have=missing\\n\")", "else", "  local p = peripheral.wrap(name)",
            "  out.write(\"have=machine\\n\")", "  local ok, err = pcall(function()",
            "    out.write(\"machineType=\" .. tostring(p.getMachineType()) .. \"\\n\")",
            "    out.write(\"running=\" .. tostring(p.isRunning()) .. \"\\n\")",
            "    out.write(\"progress=\" .. tostring(p.getProgress()) .. \"\\n\")",
            "    out.write(\"class=\" .. tostring(p.getMachineClass()) .. \"\\n\")",
            "    local t = p.getProgressTime()", "    out.write(\"burnTime=\" .. tostring(t.burnTime) .. \"\\n\")",
            "    out.write(\"fuelBurnTime=\" .. tostring(t.fuelBurnTime) .. \"\\n\")", "  end)",
            "  out.write(\"ok=\" .. tostring(ok) .. \"\\n\")",
            "  if not ok then out.write(\"error=\" .. tostring(err) .. \"\\n\") end", "end", "if sensorName then",
            "  local s = peripheral.wrap(sensorName)",
            "  out.write(\"sensorType=\" .. tostring(peripheral.getType(s)) .. \"\\n\")",
            "  out.write(\"sensorAlias=\" .. tostring(peripheral.hasType(sensorName, \"playerSensor\")) .. \"\\n\")",
            "  out.write(\"sensorRange=\" .. tostring(s.getRange()) .. \"\\n\")",
            "  local ids = s.getEntityIds(\"mob\")", "  out.write(\"sensorMobIds=\" .. tostring(#ids) .. \"\\n\")",
            "  local scan = s.sonicScan()", "  out.write(\"sensorScan=\" .. tostring(#scan) .. \"\\n\")",
            "  local loaded = os.loadAPI(\"/fuzzip/multiperipheral\")",
            "  out.write(\"fuzzipMultiLoad=\" .. tostring(loaded) .. \"\\n\")",
            "  local multiOk, multiErr = pcall(function()", "    local multi = multiperipheral.new()",
            "    out.write(\"fuzzipMultiNew=\" .. tostring(type(multi)) .. \"\\n\")", "    multi:wrap(sensorName)",
            "    out.write(\"fuzzipMultiNames=\" .. tostring(#multi:getNames()) .. \"\\n\")",
            "    local multiIds = multi:getEntityIds(\"mob\")",
            "    out.write(\"fuzzipMultiResults=\" .. tostring(#multiIds) .. \"\\n\")",

            "    local safeMulti = multiperipheral.new({ safe = true }):wrap(sensorName)",
            "    local safeIds = safeMulti:getEntityIds(\"mob\")",
            "    out.write(\"fuzzipMultiSafe=\" .. tostring(safeIds[1] ~= nil and safeIds[1].ok == true) .. \"\\n\")",
            "  end)", "  out.write(\"fuzzipMultiOk=\" .. tostring(multiOk) .. \"\\n\")",
            "  if not multiOk then out.write(\"fuzzipMultiError=\" .. tostring(multiErr) .. \"\\n\") end",
            "  local docsNoArgOk, docsNoArgErr = shell.execute(\"/fuzzip/docs\")",
            "  out.write(\"fuzzipDocsNoArg=\" .. tostring(docsNoArgOk) .. \"\\n\")",
            "  if not docsNoArgOk then out.write(\"fuzzipDocsNoArgErr=\" .. tostring(docsNoArgErr) .. \"\\n\") end",
            "  local docsOk, docsErr = shell.execute(\"/fuzzip/docs\", sensorName)",
            "  out.write(\"fuzzipDocsRun=\" .. tostring(docsOk) .. \"\\n\")",
            "  if not docsOk then out.write(\"fuzzipDocsErr=\" .. tostring(docsErr) .. \"\\n\") end",
            "  local modulesExist = fs.exists(\"/fuzzip/examples/neural_modules.lua\")",
            "  out.write(\"fuzzipNeuralModulesExists=\" .. tostring(modulesExist) .. \"\\n\")",
            "  local modf = fs.open(\"/fuzzip/examples/neural_modules.lua\", \"r\")",
            "  local modsrc = modf and modf.readAll() or \"\"", "  if modf then modf.close() end",
            "  local modfn, moderr = load(modsrc, \"@/fuzzip/examples/neural_modules.lua\")",
            "  out.write(\"fuzzipNeuralModulesLoad=\" .. tostring(modfn ~= nil) .. \"\\n\")",
            "  if not modfn then out.write(\"fuzzipNeuralModulesLoadErr=\" .. tostring(moderr) .. \"\\n\") end",
            "  local kineticExists = fs.exists(\"/fuzzip/examples/neural_kinetic.lua\")",
            "  out.write(\"fuzzipNeuralKineticExists=\" .. tostring(kineticExists) .. \"\\n\")",
            "  local kineticf = fs.open(\"/fuzzip/examples/neural_kinetic.lua\", \"r\")",
            "  local kineticsrc = kineticf and kineticf.readAll() or \"\"", "  if kineticf then kineticf.close() end",
            "  local kineticfn, kineticerr = load(kineticsrc, \"@/fuzzip/examples/neural_kinetic.lua\")",
            "  out.write(\"fuzzipNeuralKineticLoad=\" .. tostring(kineticfn ~= nil) .. \"\\n\")",
            "  if not kineticfn then out.write(\"fuzzipNeuralKineticLoadErr=\" .. tostring(kineticerr) .. \"\\n\") end",
            "  local bayExists = fs.exists(\"/fuzzip/examples/neural_bay.lua\")",
            "  out.write(\"fuzzipNeuralBayExists=\" .. tostring(bayExists) .. \"\\n\")",
            "  local bayf = fs.open(\"/fuzzip/examples/neural_bay.lua\", \"r\")",
            "  local baysrc = bayf and bayf.readAll() or \"\"", "  if bayf then bayf.close() end",
            "  local bayfn, bayerr = load(baysrc, \"@/fuzzip/examples/neural_bay.lua\")",
            "  out.write(\"fuzzipNeuralBayLoad=\" .. tostring(bayfn ~= nil) .. \"\\n\")",
            "  if not bayfn then out.write(\"fuzzipNeuralBayLoadErr=\" .. tostring(bayerr) .. \"\\n\") end",
            "  local mobExists = fs.exists(\"/fuzzip/examples/neural_mob.lua\")",
            "  out.write(\"fuzzipNeuralMobExists=\" .. tostring(mobExists) .. \"\\n\")",
            "  local mobf = fs.open(\"/fuzzip/examples/neural_mob.lua\", \"r\")",
            "  local mobsrc = mobf and mobf.readAll() or \"\"", "  if mobf then mobf.close() end",
            "  local mobfn, moberr = load(mobsrc, \"@/fuzzip/examples/neural_mob.lua\")",
            "  out.write(\"fuzzipNeuralMobLoad=\" .. tostring(mobfn ~= nil) .. \"\\n\")",
            "  if not mobfn then out.write(\"fuzzipNeuralMobLoadErr=\" .. tostring(moberr) .. \"\\n\") end",
            "  local neuralOk, neuralErr = shell.execute(\"/fuzzip/examples/neural.lua\", \"setlabel\", \"N5\")",
            "  out.write(\"fuzzipNeuralRun=\" .. tostring(neuralOk) .. \"\\n\")",
            "  if not neuralOk then out.write(\"fuzzipNeuralErr=\" .. tostring(neuralErr) .. \"\\n\") end",
            "  local neuralShellRunOk = shell.run(\"/fuzzip/examples/neural.lua\", \"setlabel\", \"N5\")",
            "  out.write(\"fuzzipNeuralShellRun=\" .. tostring(neuralShellRunOk) .. \"\\n\")",
            "  local neuralShellLineOk = shell.run(\"/fuzzip/examples/neural.lua setlabel N5\")",
            "  out.write(\"fuzzipNeuralShellLine=\" .. tostring(neuralShellLineOk) .. \"\\n\")",
            "  local nf = fs.open(\"/fuzzip/examples/neural.lua\", \"r\")",
            "  local nsrc = nf and nf.readAll() or \"\"", "  if nf then nf.close() end",
            "  local nfn, nlerr = load(nsrc, \"@/fuzzip/examples/neural.lua\")",
            "  out.write(\"fuzzipNeuralLoad=\" .. tostring(nfn ~= nil) .. \"\\n\")", "  if nfn then",
            "    local ndok, nderr = xpcall(nfn, function(e) return tostring(e) end)",
            "    out.write(\"fuzzipNeuralDofile=\" .. tostring(ndok) .. \"\\n\")",
            "    if not ndok then out.write(\"fuzzipNeuralDofileErr=\" .. tostring(nderr) .. \"\\n\") end", "  else",
            "    out.write(\"fuzzipNeuralLoadErr=\" .. tostring(nlerr) .. \"\\n\")", "  end",
            "  local types = s.getEntityTypes()", "  out.write(\"sensorHasMob=\" .. tostring(types[1]) .. \"\\n\")",
            "end", "local environmentName", "for _, n in ipairs(peripheral.getNames()) do",
            "  if peripheral.hasType(n, \"environment_sensor\") then environmentName = n end", "end",
            "if environmentName then", "  local e = peripheral.wrap(environmentName)",
            "  out.write(\"environmentType=\" .. tostring(peripheral.getType(e)) .. \"\\n\")",
            "  out.write(\"environmentBiome=\" .. tostring(e.getBiome()) .. \"\\n\")",
            "  out.write(\"environmentWeather=\" .. tostring(e.getWeather()) .. \"\\n\")",
            "  out.write(\"environmentDimension=\" .. tostring(e.getDimension()) .. \"\\n\")", "end",
            "out.write(\"done=1\\n\")", "out.close()" };
        String script = String.join("\n", lines);

        IMountedFileNormal file = fileSystem.openForWrite(STARTUP_FILE, false);
        if (file == null) {
            throw new IllegalStateException("Could not open " + STARTUP_FILE);
        }
        byte[] data = script.getBytes(StandardCharsets.UTF_8);
        file.write(data, 0, data.length, false);
        file.flush();
        file.close();
    }

    static void prepareToolStartup(ServerComputer computer) {
        // Boot once so the computer creates its filesystem, but do not install a startup script yet. The first boot
        // would otherwise run the complete fixture before runTool() has had a chance to verify the world.
        computer.turnOn();
    }

    static void runTool(ServerComputer computer, long timeoutMillis) {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        FileSystem fileSystem = waitForFileSystem(computer, deadline);
        GameTestChecks.check("tool Lua computer has a filesystem", fileSystem != null);
        if (fileSystem == null) {
            return;
        }
        try {
            writeToolStartup(fileSystem);
        } catch (Exception e) {
            GameTestChecks.check("tool Lua startup writes", false);
            System.out.println(GameTestMod.PREFIX + " FAIL writing tool startup: " + e);
            return;
        }
        computer.reboot();
        // reboot() is a no-op when the computer was never turned on, so ensure it is actually started.
        computer.turnOn();
        FileSystem afterReboot = waitForFileSystem(computer, deadline);
        String result = afterReboot == null ? null
            : waitForResult(afterReboot, deadline, TOOL_RESULT_FILE, "toolrun=2");
        GameTestChecks.check("tool Lua produced a result", result != null);
        if (result == null) {
            return;
        }
        GameTestChecks
            .check("tool Lua found its manipulator", result.contains("side=") && !result.contains("side=nil"));
        GameTestChecks.check("tool Lua reports a block target", result.contains("target=block"));
        GameTestChecks.check("tool Lua canSwing rejects the chicken", result.contains("canSwing=false"));
        GameTestChecks.check("tool Lua use(32) completes", result.contains("use=true"));
        GameTestChecks.check("tool Lua consumes one chicken", result.contains("chicken=1"));
        GameTestChecks.check("tool Lua canSwing sees the pickaxe", result.contains("canSwingPick=true"));
        GameTestChecks
            .check("tool Lua swings break the stone", result.contains("swings=") && result.contains("front=false"));
        System.out.println(GameTestMod.PREFIX + " tool Lua result: " + result.replace('\n', ' '));
    }

    private static String toolStartupScript() {
        String[] lines = new String[] { "local side", "for _, n in ipairs(peripheral.getNames()) do",
            "  if peripheral.getType(n) == \"tool_manipulator\" then side = n end", "end",
            "local out = fs.open(\"" + TOOL_RESULT_FILE + "\", \"w\")", "out.write(\"toolrun=2\\n\")",
            "out.write(\"side=\" .. tostring(side) .. \"\\n\")", "if side then", "  local t = peripheral.wrap(side)",
            "  out.write(\"target=\" .. tostring(t.getTarget().type) .. \"\\n\")",
            "  out.write(\"canSwing=\" .. tostring(t.canSwing()) .. \"\\n\")", "  local ok = t.use(32)",
            "  out.write(\"use=\" .. tostring(ok) .. \"\\n\")",
            "  out.write(\"chicken=\" .. tostring(turtle.getItemCount(1)) .. \"\\n\")", "  turtle.select(2)",
            "  out.write(\"canSwingPick=\" .. tostring(t.canSwing()) .. \"\\n\")", "  local swings = 0",
            "  while turtle.detect() and swings < 20 do", "    local swing = t.swing()",
            "    if not swing then break end", "    swings = swings + 1", "  end",
            "  out.write(\"swings=\" .. tostring(swings) .. \"\\n\")",
            "  out.write(\"front=\" .. tostring(turtle.detect()) .. \"\\n\")", "end", "out.write(\"done=1\\n\")",
            "out.close()" };
        return String.join("\n", lines);
    }

    private static void writeToolStartup(FileSystem fileSystem) throws Exception {
        String[] lines = new String[] { "local side", "for _, n in ipairs(peripheral.getNames()) do",
            "  if peripheral.getType(n) == \"tool_manipulator\" then side = n end", "end",
            "local out = fs.open(\"" + TOOL_RESULT_FILE + "\", \"w\")", "out.write(\"toolrun=2\\n\")",
            "out.write(\"side=\" .. tostring(side) .. \"\\n\")", "if side then", "  local t = peripheral.wrap(side)",
            "  out.write(\"target=\" .. tostring(t.getTarget().type) .. \"\\n\")",
            "  out.write(\"canSwing=\" .. tostring(t.canSwing()) .. \"\\n\")", "  local ok = t.use(32)",
            "  out.write(\"use=\" .. tostring(ok) .. \"\\n\")",
            "  out.write(\"chicken=\" .. tostring(turtle.getItemCount(1)) .. \"\\n\")", "  turtle.select(2)",
            "  out.write(\"canSwingPick=\" .. tostring(t.canSwing()) .. \"\\n\")", "  local swings = 0",
            "  while turtle.detect() and swings < 20 do", "    local swing = t.swing()",
            "    if not swing then break end", "    swings = swings + 1", "  end",
            "  out.write(\"swings=\" .. tostring(swings) .. \"\\n\")",
            "  out.write(\"front=\" .. tostring(turtle.detect()) .. \"\\n\")", "end", "out.write(\"done=1\\n\")",
            "out.close()" };
        String script = String.join("\n", lines);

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
        return waitForResult(fileSystem, deadline, RESULT_FILE, "run=2");
    }

    private static String waitForResult(FileSystem fileSystem, long deadline, String path, String marker) {
        while (System.currentTimeMillis() < deadline) {
            try {
                String result = readResult(fileSystem, path);
                if (result != null && result.contains(marker) && result.contains("done=1")) {
                    return result;
                }
            } catch (Exception ignored) {
                // The filesystem/computer may be between reboots; retry until the deadline.
            }
            sleep(100);
        }
        try {
            String partial = readResult(fileSystem, path);
            if (partial != null) {
                System.out.println(GameTestMod.PREFIX + " partial Lua result: " + partial.replace('\n', ' '));
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static String readResult(FileSystem fileSystem, String path) throws Exception {
        if (!fileSystem.exists(path)) {
            return null;
        }
        IMountedFileNormal file = fileSystem.openForRead(path);
        if (file == null) {
            return null;
        }
        byte[] data = file.readAll();
        file.close();
        return data == null || data.length == 0 ? null : new String(data, StandardCharsets.UTF_8);
    }

    private static int intValue(String result, String prefix) {
        for (String line : result.split("\n")) {
            if (line.startsWith(prefix)) {
                try {
                    return Integer.parseInt(
                        line.substring(prefix.length())
                            .trim());
                } catch (NumberFormatException ignored) {
                    return -1;
                }
            }
        }
        return -1;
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
