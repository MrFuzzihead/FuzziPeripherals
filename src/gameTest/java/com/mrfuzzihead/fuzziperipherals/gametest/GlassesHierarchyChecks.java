package com.mrfuzzihead.fuzziperipherals.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.content.ContentRegistry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.TileGlassesDebugHost;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.BoxObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesCoordinates;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesObjectEntry;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesSurface;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshot;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GlassesTypedSnapshotCodec;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.GroupObject;
import com.mrfuzzihead.fuzziperipherals.content.glasses.surface.TextObject;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IPeripheral;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

/**
 * W4a structural hierarchy, relative coordinates, explicit ids and codec v2 checks. Everything here runs on a
 * dedicated server through the real debug-host adapter and the host's production surface; no client is required.
 */
final class GlassesHierarchyChecks {

    private static final int HOST_X = 152;
    private static final int Y = 120;
    private static final int Z = 8;
    private static final String TEXTURE = "fuzziperipherals:textures/gui/test.png";

    private GlassesHierarchyChecks() {}

    static void run(World world) {
        if (!Config.glassesEnabled || ContentRegistry.glassesDebugHost == null) {
            return;
        }
        IntegrationTestSupport.placeStack(world, HOST_X, Y, Z, new ItemStack(ContentRegistry.glassesDebugHost));
        try {
            IPeripheral peripheral = IntegrationTestSupport.resolve(world, HOST_X, Y, Z);
            ILuaObject surface = lua(IntegrationTestSupport.call(peripheral, "getGlobalSurface"));
            TileEntity tile = world.getTileEntity(HOST_X, Y, Z);
            GameTestChecks.check(
                "glasses w4a host surface is available",
                surface != null && tile instanceof TileGlassesDebugHost);
            if (surface == null || !(tile instanceof TileGlassesDebugHost)) {
                return;
            }
            TileGlassesDebugHost host = (TileGlassesDebugHost) tile;
            GlassesSurface state = host.getGlobalSurface();
            hierarchy(surface, state);
            relative(surface, state);
            ids();
            codec(state, host);
        } catch (Throwable t) {
            GameTestChecks.check("glasses w4a checks completed without an exception", false);
            System.out.println(GameTestMod.PREFIX + " FAIL glasses w4a exception: " + t);
            t.printStackTrace();
        } finally {
            TileEntity tile = world.getTileEntity(HOST_X, Y, Z);
            if (tile instanceof TileGlassesDebugHost) {
                ((TileGlassesDebugHost) tile).invalidate();
            }
            world.setBlockToAir(HOST_X, Y, Z);
        }
    }

    private static void hierarchy(ILuaObject surface, GlassesSurface state) throws Exception {
        IntegrationTestSupport.callObject(surface, "clear");

        ILuaObject group = lua(IntegrationTestSupport.callObject(surface, "addGroup", 10.0, 10.0));
        Integer groupId = idOf(group);
        GameTestChecks.check("glasses w4a addGroup returns a group", group != null && groupId != null);
        GameTestChecks.check(
            "glasses w4a root group has parent zero",
            groupId != null && at(state, groupId) != null && at(state, groupId).getParentId() == 0);
        if (group == null || groupId == null) {
            return;
        }

        ILuaObject box = lua(IntegrationTestSupport.callObject(group, "addBox", 5.0, 6.0, 8.0, 8.0, 0xFF0000));
        Integer boxId = idOf(box);
        GameTestChecks.check(
            "glasses w4a group-scoped box has the group parent",
            boxId != null && at(state, boxId) != null && at(state, boxId).getParentId() == groupId);

        ILuaObject text = lua(IntegrationTestSupport.callObject(group, "addText", 2.0, 3.0, "w4a-child", 0xFFFFFF));
        Integer textId = idOf(text);
        GameTestChecks.check(
            "glasses w4a group-scoped text has the group parent",
            textId != null && at(state, textId) != null && at(state, textId).getParentId() == groupId);

        ILuaObject nested = lua(IntegrationTestSupport.callObject(group, "addGroup", 1.0, 1.0));
        Integer nestedId = idOf(nested);
        GameTestChecks.check(
            "glasses w4a nested group has the parent group",
            nestedId != null && at(state, nestedId) != null && at(state, nestedId).getParentId() == groupId);

        ILuaObject texture = lua(IntegrationTestSupport.callObject(nested, "addTexture", 0.0, 0.0, 8.0, 8.0, TEXTURE));
        Integer textureId = idOf(texture);
        GameTestChecks.check(
            "glasses w4a nested texture has the nested parent",
            textureId != null && at(state, textureId) != null && at(state, textureId).getParentId() == nestedId);

        ILuaObject frame = lua(IntegrationTestSupport.callObject(surface, "addFrame", 30.0, 30.0, 64.0, 32.0));
        Integer frameId = idOf(frame);
        GameTestChecks.check(
            "glasses w4a addFrame returns a clipped frame",
            frameId != null && at(state, frameId) instanceof GroupObject
                && ((GroupObject) at(state, frameId)).isClip());

        ILuaObject childFrame = lua(IntegrationTestSupport.callObject(group, "addFrame", 1.0, 2.0, 20.0, 20.0));
        Integer childFrameId = idOf(childFrame);
        GameTestChecks.check(
            "glasses w4a child frame has the group parent",
            childFrameId != null && at(state, childFrameId) != null
                && at(state, childFrameId).getParentId() == groupId
                && at(state, childFrameId) instanceof GroupObject
                && ((GroupObject) at(state, childFrameId)).isClip());

        ILuaObject frameChild = lua(IntegrationTestSupport.callObject(frame, "addBox", 2.0, 3.0, 4.0, 4.0, 0x00FF00));
        Integer frameChildId = idOf(frameChild);
        GameTestChecks.check(
            "glasses w4a frame getChildren returns the frame child",
            frameChildId != null && at(state, frameChildId) != null
                && at(state, frameChildId).getParentId() == frameId
                && tableSize(IntegrationTestSupport.callObject(frame, "getChildren")) == 1);

        ILuaObject outside = lua(IntegrationTestSupport.callObject(frame, "addBox", 70.0, 3.0, 4.0, 4.0, 0x0000FF));
        Integer outsideId = idOf(outside);

        ILuaObject emptyGroup = lua(IntegrationTestSupport.callObject(surface, "addGroup", 0.0, 0.0));
        GameTestChecks.check(
            "glasses w4a group getChildren returns direct children",
            tableSize(IntegrationTestSupport.callObject(group, "getChildren")) == 4);
        GameTestChecks.check(
            "glasses w4a nested getChildren returns the texture",
            textureId != null
                && childIds(IntegrationTestSupport.callObject(nested, "getChildren")).contains(textureId));
        GameTestChecks.check(
            "glasses w4a empty group getChildren is empty",
            emptyGroup != null && tableSize(IntegrationTestSupport.callObject(emptyGroup, "getChildren")) == 0);

        List<GlassesObject> ordered = state.orderedObjects();
        Map<Integer, Integer> positions = new HashMap<>();
        for (int i = 0; i < ordered.size(); i++) {
            positions.put(
                ordered.get(i)
                    .getId(),
                i);
        }
        boolean parentsBeforeChildren = true;
        for (GlassesObject object : ordered) {
            if (object.getParentId() == 0) {
                continue;
            }
            Integer parentPosition = positions.get(object.getParentId());
            if (parentPosition == null || parentPosition >= positions.get(object.getId())) {
                parentsBeforeChildren = false;
            }
        }
        GameTestChecks.check("glasses w4a draw order keeps parents before children", parentsBeforeChildren);

        BoxObject laterRoot = state.addBox(0, 0, 1, 1, null);
        IntegrationTestSupport.callObject(box, "setZ", 100.0);
        List<GlassesObject> orderedWithZ = state.orderedObjects();
        GameTestChecks.check(
            "glasses w4a child z does not escape its group subtree",
            indexOf(orderedWithZ, boxId) > indexOf(orderedWithZ, groupId)
                && indexOf(orderedWithZ, boxId) < indexOf(orderedWithZ, laterRoot.getId()));

        IntegrationTestSupport.callObject(group, "setOpacity", 0.5);
        GameTestChecks.check(
            "glasses w4a group opacity multiplies into the child",
            boxId != null && Math.abs(state.effectiveOpacity(at(state, boxId)) - 0.5F) < 0.0001F);
        IntegrationTestSupport.callObject(group, "setVisible", false);
        GameTestChecks.check(
            "glasses w4a hidden group hides its child",
            boxId != null && at(state, boxId) != null && !state.isEffectivelyVisible(at(state, boxId)));
        IntegrationTestSupport.callObject(group, "setVisible", true);

        GlassesObject translatedHit = state.findHit(16.0F, 23.0F);
        GameTestChecks.check(
            "glasses w4a group translation moves child hit tests",
            translatedHit != null && boxId != null && translatedHit.getId() == boxId);
        GlassesObject frameHit = state.findHit(33.0F, 34.0F);
        GameTestChecks.check(
            "glasses w4a frame clips child hit tests",
            frameHit != null && frameChildId != null
                && frameHit.getId() == frameChildId
                && (state.findHit(101.0F, 34.0F) == null || state.findHit(101.0F, 34.0F)
                    .getId() != (outsideId == null ? -1 : outsideId)));

        String frameRotation = IntegrationTestSupport.callObjectError(frame, "setRotation", 90.0);
        GameTestChecks.check(
            "glasses w4a clipped frame rejects rotation",
            frameRotation != null && frameRotation.contains("Clipped frames cannot rotate"));
        String groupRotation = IntegrationTestSupport.callObjectError(group, "setRotation", 45.0);
        GameTestChecks.check(
            "glasses w4a group with a clipped frame rejects rotation",
            groupRotation != null && groupRotation.contains("clipped frames"));

        ILuaObject rotated = lua(IntegrationTestSupport.callObject(surface, "addGroup", 0.0, 0.0));
        IntegrationTestSupport.callObject(rotated, "setRotation", 45.0);
        String frameUnder = IntegrationTestSupport.callObjectError(rotated, "addFrame", 1.0, 1.0, 10.0, 10.0);
        GameTestChecks.check(
            "glasses w4a rotated group rejects a clipped frame",
            frameUnder != null && frameUnder.contains("rotated group"));
        ILuaObject rotatedChild = lua(IntegrationTestSupport.callObject(rotated, "addGroup", 0.0, 0.0));
        String frameUnderChild = IntegrationTestSupport.callObjectError(rotatedChild, "addFrame", 1.0, 1.0, 10.0, 10.0);
        GameTestChecks.check(
            "glasses w4a frame under a rotated ancestor is rejected",
            frameUnderChild != null && frameUnderChild.contains("rotated group"));

        Object[] clearedChild = IntegrationTestSupport.callObject(surface, "clearElement", boxId);
        GameTestChecks.check(
            "glasses w4a clearElement removes a child only",
            clearedChild != null && Boolean.TRUE.equals(clearedChild[0])
                && at(state, boxId) == null
                && at(state, textId) != null
                && at(state, groupId) != null);
        IntegrationTestSupport.callObject(group, "clear");
        GameTestChecks.check(
            "glasses w4a group clear removes direct children and descendants",
            at(state, groupId) != null && state.getDirectChildren(groupId)
                .isEmpty()
                && at(state, textId) == null
                && at(state, nestedId) == null
                && at(state, textureId) == null
                && at(state, childFrameId) == null
                && at(state, frameId) != null);

        ILuaObject nestedAgain = lua(IntegrationTestSupport.callObject(group, "addGroup", 0.0, 0.0));
        Integer nestedAgainId = idOf(nestedAgain);
        ILuaObject grandchild = lua(
            IntegrationTestSupport.callObject(nestedAgain, "addBox", 0.0, 0.0, 2.0, 2.0, 0xFFFFFF));
        Integer grandchildId = idOf(grandchild);
        Object[] clearedGroup = IntegrationTestSupport.callObject(surface, "clearElement", groupId);
        GameTestChecks.check(
            "glasses w4a clearElement cascades through a group",
            clearedGroup != null && Boolean.TRUE.equals(clearedGroup[0])
                && at(state, groupId) == null
                && at(state, nestedAgainId) == null
                && at(state, grandchildId) == null
                && at(state, frameId) != null);
        Object[] clearedMissing = IntegrationTestSupport.callObject(surface, "clearElement", 999_999);
        GameTestChecks.check(
            "glasses w4a clearElement reports a missing id",
            clearedMissing != null && Boolean.FALSE.equals(clearedMissing[0]));
    }

    private static void relative(ILuaObject surface, GlassesSurface state) throws Exception {
        IntegrationTestSupport.callObject(surface, "clear");
        IntegrationTestSupport.callObject(surface, "setRelativeMode", 320, 180);
        GameTestChecks.check(
            "glasses w4a relative mode enables the virtual canvas",
            state.isRelativeModeEnabled() && state.getRelativeWidth() == 320 && state.getRelativeHeight() == 180);
        Object[] stateResult = IntegrationTestSupport.callObject(surface, "isRelativeMode");
        GameTestChecks.check(
            "glasses w4a isRelativeMode reports the canvas",
            stateResult != null && stateResult.length == 3
                && Boolean.TRUE.equals(stateResult[0])
                && IntegrationTestSupport.number(stateResult, 1) != null
                && IntegrationTestSupport.number(stateResult, 1) == 320
                && IntegrationTestSupport.number(stateResult, 2) != null
                && IntegrationTestSupport.number(stateResult, 2) == 180);

        ILuaObject anchored = lua(
            IntegrationTestSupport.callObject(surface, "addBox", -20.0, -15.0, 10.0, 10.0, 0x00FF00));
        Integer anchoredId = idOf(anchored);
        GlassesObjectEntry authored = anchoredId == null ? null : at(state, anchoredId).toEntry();
        GameTestChecks.check(
            "glasses w4a relative snapshot keeps authored root coordinates",
            authored != null && authored.x == -20.0F && authored.y == -15.0F);
        GlassesObjectEntry resolved = GlassesCoordinates.resolveRootEntry(authored, 320, 180);
        GameTestChecks
            .check("glasses w4a negative root x anchors to the right edge", resolved != null && resolved.x == 300.0F);
        GameTestChecks
            .check("glasses w4a negative root y anchors to the bottom edge", resolved != null && resolved.y == 165.0F);
        GlassesObject scaledHit = state.findHit(600.0F, 330.0F, 640, 360);
        GameTestChecks.check(
            "glasses w4a relative hit test scales actual coordinates",
            scaledHit != null && anchoredId != null && scaledHit.getId() == anchoredId);
        GlassesObject virtualHit = state.findHit(600.0F, 330.0F);
        GameTestChecks.check(
            "glasses w4a relative hit test keeps virtual space without resolution",
            virtualHit == null || anchoredId == null || virtualHit.getId() != anchoredId);

        ILuaObject relativeGroup = lua(IntegrationTestSupport.callObject(surface, "addGroup", 5.0, 5.0));
        Integer relativeGroupId = idOf(relativeGroup);
        ILuaObject localChild = lua(
            IntegrationTestSupport.callObject(relativeGroup, "addBox", -10.0, -10.0, 4.0, 4.0, 0x00FFFF));
        Integer localChildId = idOf(localChild);
        GlassesObjectEntry localEntry = localChildId == null ? null : at(state, localChildId).toEntry();
        GameTestChecks.check(
            "glasses w4a group-local negatives stay literal",
            localEntry != null && localEntry.x == -10.0F
                && localEntry.y == -10.0F
                && localEntry.parentId == (relativeGroupId == null ? -1 : relativeGroupId));

        ILuaObject zeroBox = lua(IntegrationTestSupport.callObject(surface, "addBox", -0.0, -0.0, 5.0, 5.0, 0xFFFFFF));
        Integer zeroId = idOf(zeroBox);
        GlassesObjectEntry zeroEntry = zeroId == null ? null : at(state, zeroId).toEntry();
        GlassesObjectEntry zeroResolved = GlassesCoordinates.resolveRootEntry(zeroEntry, 320, 180);
        GameTestChecks.check(
            "glasses w4a negative zero stays at the root origin",
            zeroEntry != null && zeroEntry.x == 0.0F
                && zeroEntry.y == 0.0F
                && zeroResolved != null
                && zeroResolved.x == 0.0F
                && zeroResolved.y == 0.0F);

        String zeroCanvas = IntegrationTestSupport.callObjectError(surface, "setRelativeMode", 0, 20);
        String negativeCanvas = IntegrationTestSupport.callObjectError(surface, "setRelativeMode", -1, 10);
        String halfCanvas = IntegrationTestSupport.callObjectError(surface, "setRelativeMode", 10);
        String oversizeCanvas = IntegrationTestSupport
            .callObjectError(surface, "setRelativeMode", Config.glassesMaxRelativeDimension + 1, 10);
        GameTestChecks.check(
            "glasses w4a invalid relative dimensions are rejected",
            zeroCanvas != null && negativeCanvas != null && halfCanvas != null && oversizeCanvas != null);
        GameTestChecks.check(
            "glasses w4a invalid relative dimensions keep the canvas",
            state.getRelativeWidth() == 320 && state.getRelativeHeight() == 180);

        IntegrationTestSupport.callObject(surface, "setRelativeMode");
        Object[] disabled = IntegrationTestSupport.callObject(surface, "isRelativeMode");
        GameTestChecks.check(
            "glasses w4a relative mode disables cleanly",
            disabled != null && disabled.length == 1
                && Boolean.FALSE.equals(disabled[0])
                && !state.isRelativeModeEnabled());
    }

    private static void ids() {
        GlassesSurface surface = new GlassesSurface(7777L);
        try {
            BoxObject first = surface.addBox(0, 0, 1, 1, null);
            GameTestChecks.check("glasses w4a automatic ids start at one", first.getId() == 1);

            BoxObject explicit = surface.addBoxWithId(50, 1, 2, 3, 4, 0x111111);
            GameTestChecks.check("glasses w4a addBoxWithId uses the explicit id", explicit.getId() == 50);
            explicit.setUserdata("kept");
            int countAfterExplicit = surface.getAllIds()
                .size();
            BoxObject updated = surface.addBoxWithId(50, 10, 20, 30, 40, 0x222222);
            GameTestChecks
                .check("glasses w4a same-id box update keeps identity", updated == explicit && updated.getId() == 50);
            GameTestChecks.check(
                "glasses w4a same-id box update applies state",
                updated.getX() == 10.0F && updated.getY() == 20.0F
                    && updated.getWidth() == 30.0F
                    && updated.getHeight() == 40.0F);
            GameTestChecks.check("glasses w4a same-id update preserves userdata", "kept".equals(updated.getUserdata()));
            GameTestChecks.check(
                "glasses w4a same-id update does not add an object",
                surface.getAllIds()
                    .size() == countAfterExplicit);

            TextObject automatic = surface.addText(0, 0, "next", null);
            GameTestChecks.check("glasses w4a explicit id advances the next automatic id", automatic.getId() == 51);

            String typeChange = error(() -> surface.addTextWithId(50, 0, 0, "changed", null));
            GameTestChecks.check(
                "glasses w4a type change is rejected",
                typeChange != null && typeChange.contains("different object type"));
            GameTestChecks.check(
                "glasses w4a type change leaves the surface unchanged",
                surface.getById(50) instanceof BoxObject && surface.getAllIds()
                    .size() == countAfterExplicit + 1);

            int beforeRejected = surface.getAllIds()
                .size();
            String zeroId = error(() -> surface.addBoxWithId(0, 0, 0, 1, 1, null));
            String oversizedId = error(() -> surface.addBoxWithId(Config.glassesMaxId + 1, 0, 0, 1, 1, null));
            GameTestChecks.check("glasses w4a id zero is rejected", zeroId != null && zeroId.contains("positive"));
            GameTestChecks.check(
                "glasses w4a id above the limit is rejected",
                oversizedId != null && oversizedId.contains("exceed"));
            GameTestChecks.check(
                "glasses w4a rejected ids do not add objects",
                surface.getAllIds()
                    .size() == beforeRejected);

            GroupObject explicitGroup = surface.addGroupWithId(60, 2, 3);
            BoxObject groupChild = explicitGroup.addBox(1, 1, 5, 5, null);
            GroupObject asFrame = surface.addFrameWithId(60, 4, 5, 20, 20);
            GameTestChecks.check(
                "glasses w4a group to frame upsert keeps identity and children",
                asFrame == explicitGroup && asFrame.isClip()
                    && surface.getById(groupChild.getId()) != null
                    && surface.getById(groupChild.getId())
                        .getParentId() == 60
                    && surface.getDirectChildren(60)
                        .size() == 1);

            GroupObject rotated = surface.addGroupWithId(70, 0, 0);
            rotated.setRotation(45);
            String rotatedToFrame = error(() -> surface.addFrameWithId(70, 0, 0, 10, 10));
            GameTestChecks.check(
                "glasses w4a rotated group cannot become a frame",
                rotatedToFrame != null && rotatedToFrame.contains("Clipped frames cannot rotate")
                    && surface.getById(70) instanceof GroupObject
                    && !((GroupObject) surface.getById(70)).isClip());

            boolean cleared = surface.clearElement(60);
            GameTestChecks.check(
                "glasses w4a clearElement cascades through an explicit-id group",
                cleared && surface.getById(60) == null && surface.getById(groupChild.getId()) == null);
            boolean clearedAgain = surface.clearElement(60);
            GameTestChecks.check("glasses w4a clearElement reports a cleared explicit id once", !clearedAgain);

            TextObject afterExplicit = surface.addText(0, 0, "after", null);
            GameTestChecks.check("glasses w4a automatic ids continue after explicit ids", afterExplicit.getId() == 71);
        } catch (Exception e) {
            GameTestChecks.check("glasses w4a id checks completed without an exception", false);
            System.out.println(GameTestMod.PREFIX + " FAIL glasses w4a id exception: " + e);
            e.printStackTrace();
        }
    }

    private static void codec(GlassesSurface surface, TileGlassesDebugHost host) throws Exception {
        surface.clear();
        surface.setRelativeMode(400, 300);
        GroupObject root = surface.addGroup(1, 2);
        GroupObject frame = root.addFrame(4, 5, 100, 50);
        BoxObject box = frame.addBox(2, 3, 10, 10, 0xABCDEF);
        TextObject anchor = surface.addText(-10, -12, "anchor", 0xFFFFFF);

        ByteBuf buffer = Unpooled.buffer();
        GlassesTypedSnapshotCodec.encode(surface, 7, buffer);
        GlassesTypedSnapshot snapshot = GlassesTypedSnapshotCodec.decode(buffer);

        GameTestChecks.check(
            "glasses w4a codec constant tracks W4b v4 while plain surfaces still encode v2",
            GlassesTypedSnapshotCodec.VERSION == GlassesTypedSnapshotCodec.VERSION_4
                && buffer.getUnsignedShort(4) == GlassesTypedSnapshotCodec.VERSION_2);
        GameTestChecks
            .check("glasses w4a codec round-trip keeps the terminal id", snapshot.terminalId == host.getTerminalId());
        GameTestChecks.check("glasses w4a codec round-trip keeps the revision", snapshot.revision == 7);
        GameTestChecks.check(
            "glasses w4a codec round-trip keeps the relative canvas",
            snapshot.relativeWidth == 400 && snapshot.relativeHeight == 300);
        GameTestChecks.check("glasses w4a codec round-trip keeps the object count", snapshot.objects.size() == 4);

        GlassesObjectEntry rootEntry = entry(snapshot.objects, root.getId());
        GlassesObjectEntry frameEntry = entry(snapshot.objects, frame.getId());
        GlassesObjectEntry boxEntry = entry(snapshot.objects, box.getId());
        GlassesObjectEntry anchorEntry = entry(snapshot.objects, anchor.getId());
        GameTestChecks.check(
            "glasses w4a codec round-trip keeps group parents",
            rootEntry != null && rootEntry.type == GlassesObjectEntry.GROUP
                && rootEntry.parentId == 0
                && frameEntry != null
                && frameEntry.parentId == root.getId()
                && boxEntry != null
                && boxEntry.parentId == frame.getId()
                && anchorEntry != null
                && anchorEntry.parentId == 0);
        GameTestChecks.check(
            "glasses w4a codec round-trip keeps the frame clip",
            frameEntry != null && frameEntry.clip
                && frameEntry.width == 100.0F
                && frameEntry.height == 50.0F
                && frameEntry.x == 4.0F
                && frameEntry.y == 5.0F);
        GameTestChecks.check(
            "glasses w4a codec round-trip keeps negative root coordinates",
            anchorEntry != null && anchorEntry.x == -10.0F && anchorEntry.y == -12.0F);

        ByteBuf versionOne = Unpooled.buffer();
        versionOne.writeInt(GlassesTypedSnapshotCodec.MAGIC);
        versionOne.writeShort(1);
        boolean rejected = false;
        String rejection = null;
        try {
            GlassesTypedSnapshotCodec.decode(versionOne);
        } catch (IllegalArgumentException e) {
            rejected = e.getMessage() != null && e.getMessage()
                .contains("version");
            rejection = e.getMessage();
        }
        GameTestChecks.check(
            "glasses w4a codec rejects version one",
            rejected || "unsupported typed snapshot version 1".equals(rejection));
    }

    private static ILuaObject lua(Object[] result) {
        return result != null && result.length > 0 && result[0] instanceof ILuaObject ? (ILuaObject) result[0] : null;
    }

    private static Integer idOf(ILuaObject object) {
        return object == null ? null
            : IntegrationTestSupport.number(IntegrationTestSupport.callObject(object, "getId"), 0);
    }

    private static int tableSize(Object[] result) {
        return result != null && result.length > 0 && result[0] instanceof Map ? ((Map<?, ?>) result[0]).size() : -1;
    }

    private static java.util.Set<Integer> childIds(Object[] result) {
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        if (result == null || result.length == 0 || !(result[0] instanceof Map)) {
            return ids;
        }
        for (Object value : ((Map<?, ?>) result[0]).values()) {
            Integer id = value instanceof ILuaObject
                ? IntegrationTestSupport.number(IntegrationTestSupport.callObject((ILuaObject) value, "getId"), 0)
                : null;
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }

    private static GlassesObject at(GlassesSurface surface, Integer id) {
        return id == null ? null : surface.getById(id);
    }

    private static int indexOf(List<GlassesObject> objects, Integer id) {
        if (id == null) {
            return -1;
        }
        for (int i = 0; i < objects.size(); i++) {
            if (objects.get(i)
                .getId() == id) {
                return i;
            }
        }
        return -1;
    }

    private static GlassesObjectEntry entry(List<GlassesObjectEntry> entries, int id) {
        for (GlassesObjectEntry entry : entries) {
            if (entry.id == id) {
                return entry;
            }
        }
        return null;
    }

    private static String error(Action action) {
        try {
            action.run();
            return null;
        } catch (LuaException e) {
            return e.getMessage();
        } catch (Exception e) {
            return e.getMessage() == null ? e.toString() : e.getMessage();
        }
    }

    private interface Action {

        void run() throws Exception;
    }
}
