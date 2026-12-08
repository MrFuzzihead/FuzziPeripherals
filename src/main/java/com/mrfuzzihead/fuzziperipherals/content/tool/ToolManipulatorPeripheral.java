package com.mrfuzzihead.fuzziperipherals.content.tool;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.mrfuzzihead.fuzziperipherals.Config;
import com.mrfuzzihead.fuzziperipherals.core.util.EntityNames;

import dan200.computercraft.ComputerCraft;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaEnvironment;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.ITurtleCommand;
import dan200.computercraft.api.turtle.TurtleAnimation;
import dan200.computercraft.api.turtle.TurtleCommandResult;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.core.lua.lib.LuaEnvironment;
import dan200.computercraft.shared.turtle.core.InteractDirection;

/**
 * The Manipulative upgrade's programmable right/left click surface.
 *
 * <p>
 * The method names and tuple results intentionally match CCTweaks. The implementation adds
 * explicit policy checks and a side-effect-free target probe path, but does not change the old
 * Lua contract.
 * </p>
 */
public class ToolManipulatorPeripheral implements IPeripheral {

    private static final double RANGE = 0.65D;

    private static final String[] METHOD_NAMES = new String[] { "use", "useUp", "useDown", "canUse", "canUseUp",
        "canUseDown", "swing", "swingUp", "swingDown", "canSwing", "canSwingUp", "canSwingDown", "getTarget",
        "getTargetUp", "getTargetDown", };

    private static final ILuaTask NOOP_TASK = new ILuaTask() {

        @Override
        public Object[] execute() {
            return null;
        }
    };

    private final ITurtleAccess access;
    private final IToolHostPlayer player;
    private final TurtleSide side;
    private final ToolHitResolver hits;

    public ToolManipulatorPeripheral(ITurtleAccess access, IToolHostPlayer player, TurtleSide side) {
        this(access, player, side, ToolHitResolver.DEFAULT);
    }

    ToolManipulatorPeripheral(ITurtleAccess access, IToolHostPlayer player, TurtleSide side, ToolHitResolver hits) {
        this.access = access;
        this.player = player;
        this.side = side;
        this.hits = hits;
    }

    @Override
    public String getType() {
        return "tool_manipulator";
    }

    @Override
    public String[] getMethodNames() {
        return METHOD_NAMES;
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] args)
        throws LuaException, InterruptedException {
        switch (method) {
            case 0:
                return use(computer, context, InteractDirection.Forward, args);
            case 1:
                return use(computer, context, InteractDirection.Up, args);
            case 2:
                return use(computer, context, InteractDirection.Down, args);
            case 3:
                return ToolLuaResults.wrap(canUse(computer, context, InteractDirection.Forward, args));
            case 4:
                return ToolLuaResults.wrap(canUse(computer, context, InteractDirection.Up, args));
            case 5:
                return ToolLuaResults.wrap(canUse(computer, context, InteractDirection.Down, args));
            case 6:
                return swing(computer, context, InteractDirection.Forward, args);
            case 7:
                return swing(computer, context, InteractDirection.Up, args);
            case 8:
                return swing(computer, context, InteractDirection.Down, args);
            case 9:
                return ToolLuaResults.wrap(canSwing(computer, context, InteractDirection.Forward, args));
            case 10:
                return ToolLuaResults.wrap(canSwing(computer, context, InteractDirection.Up, args));
            case 11:
                return ToolLuaResults.wrap(canSwing(computer, context, InteractDirection.Down, args));
            case 12:
                return ToolLuaResults.wrap(getTarget(computer, context, InteractDirection.Forward, args));
            case 13:
                return ToolLuaResults.wrap(getTarget(computer, context, InteractDirection.Up, args));
            case 14:
                return ToolLuaResults.wrap(getTarget(computer, context, InteractDirection.Down, args));
            default:
                throw new LuaException("No such method " + method);
        }
    }

    static int parseDuration(Object[] args) throws LuaException {
        if (args.length <= 0 || args[0] == null) {
            return 0;
        }
        if (!(args[0] instanceof Number)) {
            throw new LuaException("Expected number for argument #1");
        }
        int duration = ((Number) args[0]).intValue();
        if (duration < 0) {
            throw new LuaException("Duration must be >= 0");
        }
        return duration;
    }

    static boolean parseSneak(Object[] args, int index) throws LuaException {
        if (args.length <= index || args[index] == null) {
            return false;
        }
        if (args[index] instanceof Boolean) {
            return (Boolean) args[index];
        }
        throw new LuaException("Expected boolean for argument #" + (index + 1));
    }

    static boolean isActionDisabled(String action) {
        for (String disabled : ComputerCraft.turtleDisabledActions) {
            if (disabled != null && disabled.equalsIgnoreCase(action)) {
                return true;
            }
        }
        return false;
    }

    static Object[] disabled(String action) {
        return new Object[] { false, "Turtle action \"" + action + "\" is disabled" };
    }

    // region Use

    public Object[] use(final IComputerAccess computer, ILuaContext context, InteractDirection direction, Object[] args)
        throws LuaException, InterruptedException {
        if (isActionDisabled("tool")) {
            return disabled("tool");
        }
        if (!Config.toolHostAllowUse) {
            return new Object[] { false, "Tool Manipulator use is disabled" };
        }

        final int duration = parseDuration(args);
        final boolean sneak = parseSneak(args, 1);
        final int dir = direction.toWorldDir(access);

        MethodResult result = context.executeMainThreadTask(new ILuaTask() {

            @Override
            public Object[] execute() throws LuaException {
                return doUse(computer, dir, sneak, duration);
            }
        });
        return ToolLuaResults.wrap(afterDelay(computer, result, duration));
    }

    static MethodResult afterDelay(IComputerAccess computer, MethodResult result, int duration) throws LuaException {
        if (duration <= 0) {
            return result;
        }
        if (result.isImmediate()) {
            return waitThen(computer, duration, result.getResults());
        }
        return MethodResult.pullEvent(event -> {
            MethodResult next = result.resumeWith(event);
            if (next == null) {
                return null;
            }
            if (!next.isImmediate()) {
                return next;
            }
            return waitThen(computer, duration, next.getResults());
        });
    }

    private static MethodResult waitThen(IComputerAccess computer, int duration, Object[] values) throws LuaException {
        long id = LuaEnvironment.instance.issueTask(computer, NOOP_TASK, duration);
        return MethodResult.pullEvent(
            event -> MethodResult.matches(event, ILuaEnvironment.EVENT_NAME, id) ? MethodResult.of(values) : null);
    }

    public Object[] doUse(IComputerAccess computer, int direction, boolean sneak, int duration) throws LuaException {
        player.load(access, direction, sneak);
        ForgeDirection fDirection = ForgeDirection.VALID_DIRECTIONS[direction];
        MovingObjectPosition hit = findHit(fDirection, RANGE);
        ItemStack stack = player.getItem(access);
        World world = player.getWorld();

        try {
            if (stack != null && ToolBucketInteraction.isBucket(stack) && !Config.toolHostAllowBucket) {
                return new Object[] { false, "Tool Manipulator buckets are disabled" };
            }
            if (stack != null) {
                TurtleCommandResult bucket = ToolBucketInteraction
                    .use(access, player.asPlayer(), stack, fDirection, hit);
                if (bucket != null) {
                    return bucket.isSuccess()
                        ? (bucket.getResults() == null ? new Object[] { true } : prependTrue(bucket.getResults()))
                        : new Object[] { false, bucket.getErrorMessage() };
                }
                if (PortalGunToolInteraction.isAvailable() && PortalGunToolInteraction.isPortalGun(stack)) {
                    return PortalGunToolInteraction.shoot(player.asPlayer(), stack, PortalGunToolInteraction.ORANGE)
                        ? new Object[] { true, "portal" }
                        : new Object[] { false, "Portal gun could not fire" };
                }
            }

            if (hit != null) {
                switch (hit.typeOfHit) {
                    case ENTITY:
                        if (canInteractWithEntity(hit.entityHit, stack) && player.interactWith(hit.entityHit)) {
                            return new Object[] { true, "entity", "interact" };
                        }
                        break;
                    case BLOCK:
                        Object[] blockResult = tryUseOnBlock(world, hit, stack, resolveSide(hit));
                        if (blockResult != null) {
                            return blockResult;
                        }
                        break;
                    default:
                        break;
                }
            }

            if (stack != null && !ForgeEventFactory
                .onPlayerInteract(player.asPlayer(), PlayerInteractEvent.Action.RIGHT_CLICK_AIR, 0, 0, 0, -1, world)
                .isCanceled()) {
                player.moveTowards(fDirection, 0.6D);
                duration = Math.min(duration, stack.getMaxItemUseDuration());
                ItemStack old = stack.copy();
                ItemStack result = stack.useItemRightClick(world, player.asPlayer());
                boolean using = player.finishUseItem(duration);
                if (using || !ItemStack.areItemStacksEqual(old, result)) {
                    player.setHeldItem(result);
                    return new Object[] { true, "item", "use" };
                }
                return new Object[] { false };
            }
        } finally {
            closeFakeContainer();
            resetMerchant(hit);
            player.unload(access);
        }
        return new Object[] { false };
    }

    private void closeFakeContainer() {
        FakePlayer fake = player.asPlayer();
        if (fake != null && fake.openContainer != null && fake.openContainer != fake.inventoryContainer) {
            fake.closeScreen();
        }
    }

    /**
     * Some modded merchants do not use ContainerMerchant's close hook. Clear the fake customer
     * defensively so a merchant cannot stay locked to the turtle.
     */
    private void resetMerchant(MovingObjectPosition hit) {
        if (hit == null || !(hit.entityHit instanceof IMerchant)) {
            return;
        }
        IMerchant merchant = (IMerchant) hit.entityHit;
        if (merchant.getCustomer() == player.asPlayer()) {
            merchant.setCustomer(null);
        }
    }

    public Object[] tryUseOnBlock(World world, MovingObjectPosition hit, ItemStack stack, int side) {
        int x = hit.blockX;
        int y = hit.blockY;
        int z = hit.blockZ;
        if (world.getBlock(x, y, z)
            .isAir(world, x, y, z)) {
            return null;
        }
        if (ComputerCraft.turtlesObeyBlockProtection
            && !ComputerCraft.isBlockEditable(world, x, y, z, player.asPlayer())) {
            return new Object[] { false, "Cannot use protected block" };
        }
        if (ForgeEventFactory
            .onPlayerInteract(player.asPlayer(), PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK, x, y, z, side, world)
            .isCanceled()) {
            return new Object[] { true, "block", "interact" };
        }
        return onPlayerRightClick(stack, x, y, z, side, hit.hitVec);
    }

    public Object[] onPlayerRightClick(ItemStack stack, int x, int y, int z, int side, Vec3 look) {
        float xCoord = (float) look.xCoord - (float) x;
        float yCoord = (float) look.yCoord - (float) y;
        float zCoord = (float) look.zCoord - (float) z;
        World world = player.getWorld();
        EntityPlayer asPlayer = player.asPlayer();

        if (stack != null && stack.getItem() != null
            && stack.getItem()
                .onItemUseFirst(stack, asPlayer, world, x, y, z, side, xCoord, yCoord, zCoord)) {
            return new Object[] { true, "item", "use" };
        }

        if (!player.isSneaking() || stack == null
            || stack.getItem()
                .doesSneakBypassUse(world, x, y, z, asPlayer)) {
            if (world.getBlock(x, y, z)
                .onBlockActivated(world, x, y, z, asPlayer, side, xCoord, yCoord, zCoord)) {
                return new Object[] { true, "block", "interact" };
            }
        }

        if (stack == null) {
            return null;
        }
        if (stack.getItem() instanceof ItemBlock) {
            if (!Config.toolHostAllowPlace || isActionDisabled("place")) {
                return new Object[] { false, "Turtle action \"place\" is disabled" };
            }

            ItemBlock itemBlock = (ItemBlock) stack.getItem();
            ForgeDirection direction = ForgeDirection.VALID_DIRECTIONS[side];
            int placeX = x + direction.offsetX;
            int placeY = y + direction.offsetY;
            int placeZ = z + direction.offsetZ;
            if (world.getBlock(x, y, z)
                .isReplaceable(world, x, y, z)) {
                placeX = x;
                placeY = y;
                placeZ = z;
            }
            if (ComputerCraft.turtlesObeyBlockProtection
                && !ComputerCraft.isBlockEditable(world, placeX, placeY, placeZ, asPlayer)) {
                return new Object[] { false, "Cannot place protected block" };
            }
            if (!world
                .canPlaceEntityOnSide(itemBlock.field_150939_a, placeX, placeY, placeZ, false, side, null, stack)) {
                return null;
            }
        }

        if (stack.tryPlaceItemIntoWorld(asPlayer, world, x, y, z, side, xCoord, yCoord, zCoord)) {
            if (stack.stackSize <= 0) {
                MinecraftForge.EVENT_BUS.post(new PlayerDestroyItemEvent(asPlayer, stack));
            }
            return new Object[] { true, "place" };
        }
        return null;
    }

    // endregion

    // region Swing

    public Object[] swing(final IComputerAccess computer, ILuaContext context, InteractDirection direction,
        Object[] args) throws LuaException, InterruptedException {
        if (isActionDisabled("tool")) {
            return disabled("tool");
        }
        final boolean sneak = parseSneak(args, 0);
        final int dir = direction.toWorldDir(access);

        return access.executeCommand(context, new ITurtleCommand() {

            @Override
            public TurtleCommandResult execute(ITurtleAccess iTurtleAccess) {
                try {
                    return doSwing(computer, dir, sneak);
                } catch (LuaException e) {
                    return TurtleCommandResult.failure(e.getMessage());
                }
            }
        });
    }

    public TurtleCommandResult doSwing(IComputerAccess computer, int direction, boolean sneak) throws LuaException {
        player.load(access, direction, sneak);
        ForgeDirection fDirection = ForgeDirection.VALID_DIRECTIONS[direction];
        ItemStack stack = player.getItem(access);
        TurtleAnimation animation = side == TurtleSide.Left ? TurtleAnimation.SwingLeftTool
            : TurtleAnimation.SwingRightTool;
        MovingObjectPosition hit = findHit(fDirection, RANGE);

        try {
            if (PortalGunToolInteraction.isAvailable() && PortalGunToolInteraction.isPortalGun(stack)) {
                if (!PortalGunToolInteraction.shoot(player.asPlayer(), stack, PortalGunToolInteraction.BLUE)) {
                    return TurtleCommandResult.failure("Portal gun could not fire");
                }
                access.playAnimation(animation);
                return TurtleCommandResult.success(new Object[] { "portal" });
            }
            if (hit != null) {
                switch (hit.typeOfHit) {
                    case ENTITY:
                        if (!Config.toolHostAllowAttack || isActionDisabled("attack")) {
                            return TurtleCommandResult.failure("Turtle attack is disabled");
                        }
                        TurtleCommandResult attack = player.attack(access, hit.entityHit);
                        if (attack.isSuccess()) {
                            access.playAnimation(animation);
                        }
                        return attack;
                    case BLOCK:
                        if (!Config.toolHostAllowDig || isActionDisabled("dig")) {
                            return TurtleCommandResult.failure("Turtle dig is disabled");
                        }
                        TurtleCommandResult dig = player.dig(access, direction);
                        if (dig.isSuccess()) {
                            access.playAnimation(animation);
                        }
                        return dig;
                    default:
                        break;
                }
            }
        } finally {
            player.unload(access);
        }
        return TurtleCommandResult.failure("Nothing to do here");
    }

    // endregion

    // region Probes

    public MethodResult canUse(final IComputerAccess computer, ILuaContext context, InteractDirection dir,
        Object[] args) throws LuaException, InterruptedException {
        if (isActionDisabled("tool") || !Config.toolHostAllowUse) {
            return MethodResult.of(false);
        }
        final int direction = dir.toWorldDir(access);
        return context.executeMainThreadTask(new ILuaTask() {

            @Override
            public Object[] execute() throws LuaException {
                player.load(access, direction, false);
                ItemStack stack = player.getHeldItem();
                ForgeDirection fDirection = ForgeDirection.VALID_DIRECTIONS[direction];
                MovingObjectPosition hit = findHit(fDirection, RANGE);
                try {
                    if (stack != null && ToolBucketInteraction.isBucket(stack) && !Config.toolHostAllowBucket) {
                        return new Object[] { false };
                    }
                    if (ToolBucketInteraction.canUse(access, player.asPlayer(), stack, fDirection, hit)) {
                        return new Object[] { true };
                    }
                    if (PortalGunToolInteraction.isAvailable() && PortalGunToolInteraction.isPortalGun(stack)) {
                        return new Object[] { true };
                    }
                    if (hit == null) {
                        return new Object[] { stack != null && hasRightClickBehaviour(stack) };
                    }
                    switch (hit.typeOfHit) {
                        case ENTITY:
                            return new Object[] {
                                hit.entityHit != null && canInteractWithEntity(hit.entityHit, stack) };
                        case BLOCK:
                            return new Object[] { canUseOnBlock(hit, stack, resolveSide(hit)) };
                        default:
                            return new Object[] { false };
                    }
                } finally {
                    player.unload(access);
                }
            }
        });
    }

    boolean canUseOnBlock(MovingObjectPosition hit, ItemStack stack, int side) {
        World world = player.getWorld();
        int x = hit.blockX;
        int y = hit.blockY;
        int z = hit.blockZ;
        Block block = world.getBlock(x, y, z);
        if (block == null || block.isAir(world, x, y, z)) {
            return false;
        }
        if (ComputerCraft.turtlesObeyBlockProtection
            && !ComputerCraft.isBlockEditable(world, x, y, z, player.asPlayer())) {
            return false;
        }

        if (stack != null && stack.getItem() instanceof ItemBlock) {
            ForgeDirection direction = ForgeDirection.VALID_DIRECTIONS[side];
            int placeX = x + direction.offsetX;
            int placeY = y + direction.offsetY;
            int placeZ = z + direction.offsetZ;
            if (block.isReplaceable(world, x, y, z)) {
                placeX = x;
                placeY = y;
                placeZ = z;
            }
            if (ComputerCraft.turtlesObeyBlockProtection
                && !ComputerCraft.isBlockEditable(world, placeX, placeY, placeZ, player.asPlayer())) {
                return false;
            }
            ItemBlock itemBlock = (ItemBlock) stack.getItem();
            if (world
                .canPlaceEntityOnSide(itemBlock.field_150939_a, placeX, placeY, placeZ, false, side, null, stack)) {
                return true;
            }
        }

        if (!player.isSneaking() || stack == null
            || stack.getItem()
                .doesSneakBypassUse(world, x, y, z, player.asPlayer())) {
            int metadata = world.getBlockMetadata(x, y, z);
            return block.hasTileEntity(metadata);
        }
        return false;
    }

    static boolean canInteractWithEntity(net.minecraft.entity.Entity entity, ItemStack stack) {
        if (entity == null) {
            return false;
        }
        if (stack != null) {
            return true;
        }
        if (!Config.toolHostAllowEmptyHandEntity) {
            return false;
        }
        return !(entity instanceof EntityPlayer) || Config.toolHostAllowEmptyHandEntityPlayers;
    }

    static boolean hasRightClickBehaviour(ItemStack stack) {
        return stack != null && stack.getItem() != null && !(stack.getItem() instanceof ItemBlock);
    }

    public MethodResult canSwing(final IComputerAccess computer, ILuaContext context, InteractDirection dir,
        Object[] args) throws LuaException, InterruptedException {
        if (isActionDisabled("tool")) {
            return MethodResult.of(false);
        }
        final int direction = dir.toWorldDir(access);
        return context.executeMainThreadTask(new ILuaTask() {

            @Override
            public Object[] execute() throws LuaException {
                player.load(access, direction, false);
                ItemStack stack = player.getHeldItem();
                ForgeDirection fDirection = ForgeDirection.VALID_DIRECTIONS[direction];
                MovingObjectPosition hit = findHit(fDirection, RANGE);
                try {
                    if (PortalGunToolInteraction.isAvailable() && PortalGunToolInteraction.isPortalGun(stack)) {
                        return new Object[] { true };
                    }
                    if (hit != null) {
                        if (hit.entityHit != null && (!Config.toolHostAllowAttack || isActionDisabled("attack"))) {
                            return new Object[] { false };
                        }
                        if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                            && (!Config.toolHostAllowDig || isActionDisabled("dig"))) {
                            return new Object[] { false };
                        }
                        if (hit.entityHit != null) {
                            return new Object[] { true };
                        }
                        if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                            Block block = access.getWorld()
                                .getBlock(hit.blockX, hit.blockY, hit.blockZ);
                            int meta = access.getWorld()
                                .getBlockMetadata(hit.blockX, hit.blockY, hit.blockZ);
                            if (block.canHarvestBlock(player.asPlayer(), meta)) {
                                return new Object[] { true };
                            }
                        }
                    }
                    return new Object[] { false };
                } finally {
                    player.unload(access);
                }
            }
        });
    }

    // endregion

    // region Target inspection

    /**
     * Side-effect-free target snapshot for a direction. This is an addition over the CCTweaks
     * twelve-method surface: programs can inspect what they are about to act on before changing
     * the world.
     */
    public MethodResult getTarget(final IComputerAccess computer, ILuaContext context,
        final InteractDirection direction, Object[] args) throws LuaException, InterruptedException {
        return context.executeMainThreadTask(new ILuaTask() {

            @Override
            public Object[] execute() {
                return getTargetNow(direction);
            }
        });
    }

    /** Synchronous target snapshot; callers must already be on the server thread. */
    public Object[] getTargetNow(InteractDirection direction) {
        int dir = direction.toWorldDir(access);
        player.load(access, dir, false);
        try {
            MovingObjectPosition hit = findHit(ForgeDirection.VALID_DIRECTIONS[dir], RANGE);
            Map<Object, Object> result = new LinkedHashMap<>();
            if (hit == null) {
                result.put("type", "none");
                return new Object[] { result };
            }

            Vec3 origin = Vec3.createVectorHelper(player.getX(), player.getY(), player.getZ());
            if (hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && hit.entityHit != null) {
                result.put("type", "entity");
                result.put("id", hit.entityHit.getEntityId());
                result.put("name", hit.entityHit.getCommandSenderName());
                result.put(
                    "uuid",
                    hit.entityHit.getUniqueID()
                        .toString());
                EntityNames.putEntity(result, hit.entityHit);
                result.put("distance", hit.entityHit.getDistanceToEntity(player.asPlayer()));
                return new Object[] { result };
            }

            result.put("type", "block");
            result.put("x", hit.blockX);
            result.put("y", hit.blockY);
            result.put("z", hit.blockZ);
            result.put("dx", hit.blockX - (int) Math.floor(player.getX()));
            result.put("dy", hit.blockY - (int) Math.floor(player.getY()));
            result.put("dz", hit.blockZ - (int) Math.floor(player.getZ()));
            result.put("side", hit.sideHit);
            Block hitBlock = access.getWorld()
                .getBlock(hit.blockX, hit.blockY, hit.blockZ);
            result.put("name", Block.blockRegistry.getNameForObject(hitBlock));
            EntityNames.putBlock(result, hitBlock);
            result.put(
                "meta",
                access.getWorld()
                    .getBlockMetadata(hit.blockX, hit.blockY, hit.blockZ));
            result.put(
                "tile",
                access.getWorld()
                    .getTileEntity(hit.blockX, hit.blockY, hit.blockZ) == null ? null
                        : access.getWorld()
                            .getTileEntity(hit.blockX, hit.blockY, hit.blockZ)
                            .getClass()
                            .getName());
            result.put("distance", hit.hitVec == null ? 0.0D : hit.hitVec.distanceTo(origin));
            result.put(
                "protected",
                ComputerCraft.turtlesObeyBlockProtection && !ComputerCraft
                    .isBlockEditable(access.getWorld(), hit.blockX, hit.blockY, hit.blockZ, player.asPlayer()));
            result.put(
                "canHarvest",
                access.getWorld()
                    .getBlock(hit.blockX, hit.blockY, hit.blockZ)
                    .canHarvestBlock(
                        player.asPlayer(),
                        result.get("meta") instanceof Number ? ((Number) result.get("meta")).intValue() : 0));
            return new Object[] { result };
        } finally {
            player.unload(access);
        }
    }

    static int resolveSide(MovingObjectPosition hit) {
        if (hit.sideHit >= 0 && hit.sideHit < ForgeDirection.VALID_DIRECTIONS.length) {
            return hit.sideHit;
        }
        if (hit.hitVec == null) {
            return ForgeDirection.UP.ordinal();
        }

        double x = hit.hitVec.xCoord - hit.blockX;
        double y = hit.hitVec.yCoord - hit.blockY;
        double z = hit.hitVec.zCoord - hit.blockZ;
        double distance = Math.min(Math.min(x, 1 - x), Math.min(y, 1 - y));
        int side = distance == x ? ForgeDirection.WEST.ordinal()
            : distance == 1 - x ? ForgeDirection.EAST.ordinal()
                : distance == y ? ForgeDirection.DOWN.ordinal() : ForgeDirection.UP.ordinal();
        double zDistance = Math.min(z, 1 - z);
        if (zDistance < distance) {
            side = zDistance == z ? ForgeDirection.NORTH.ordinal() : ForgeDirection.SOUTH.ordinal();
        }
        return side;
    }

    public MovingObjectPosition findHit(ForgeDirection facing, double range) {
        return hits.find(player.getWorld(), player.getX(), player.getY(), player.getZ(), facing, range);
    }

    @Override
    public void attach(IComputerAccess computer) {}

    @Override
    public void detach(IComputerAccess computer) {}

    @Override
    public boolean equals(Object other) {
        return other == this
            || (other instanceof ToolManipulatorPeripheral && side == ((ToolManipulatorPeripheral) other).side
                && access.equals(((ToolManipulatorPeripheral) other).access));
    }

    @Override
    public int hashCode() {
        return 31 * access.hashCode() + side.hashCode();
    }

    @Override
    public boolean equals(IPeripheral other) {
        return equals((Object) other);
    }

    private static Object[] prependTrue(Object[] values) {
        Object[] returned = new Object[values.length + 1];
        returned[0] = true;
        System.arraycopy(values, 0, returned, 1, values.length);
        return returned;
    }

    public static Object[] toObjectArray(TurtleCommandResult result) {
        if (result.isSuccess()) {
            Object[] values = result.getResults();
            if (values == null) {
                return new Object[] { true };
            }
            Object[] returned = new Object[values.length + 1];
            returned[0] = true;
            System.arraycopy(values, 0, returned, 1, values.length);
            return returned;
        }
        String message = result.getErrorMessage();
        return message == null ? new Object[] { false } : new Object[] { false, message };
    }
}
