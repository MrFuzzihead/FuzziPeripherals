package com.mrfuzzihead.fuzziperipherals.client.neural;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelChicken;
import net.minecraft.client.model.ModelCreeper;
import net.minecraft.client.model.ModelIronGolem;
import net.minecraft.client.model.ModelQuadruped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelSnowMan;
import net.minecraft.client.model.ModelSpider;
import net.minecraft.client.model.ModelVillager;
import net.minecraft.client.model.ModelWolf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Timer;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Renders a mob-attached Neural Interface on the entity's actual head renderer. The render replays the living
 * renderer's model-space transform (including model-specific callbacks) and then applies the head renderer's live
 * pivot and rotation, mapping the shared biped-head geometry into that head's primary box so it tracks head
 * movement instead of following only the body/entity transform.
 */
@SideOnly(Side.CLIENT)
public final class MobNeuralInterfaceRenderer {

    private static final float MODEL_SCALE = 0.0625F;
    private static final float RAD_TO_DEG = 180.0F / (float) Math.PI;

    /** Bounds of the standard biped head box used by {@link ModelNeuralInterface}'s geometry. */
    private static final float SHARED_MIN_X = -4.0F;
    private static final float SHARED_MIN_Y = -8.0F;
    private static final float SHARED_MIN_Z = -4.0F;
    private static final float SHARED_WIDTH = 8.0F;
    private static final float SHARED_HEIGHT = 8.0F;
    private static final float SHARED_DEPTH = 8.0F;
    /** Front-most Z of the shared interface geometry (main front face) relative to the shared head origin. */
    private static final float SHARED_INTERFACE_FRONT_Z = -5.1F;

    @SubscribeEvent
    public void onRenderLivingPost(RenderLivingEvent.Post event) {
        if (event == null || event.entity == null || event.entity instanceof EntityPlayer) {
            return;
        }
        EntityLivingBase entity = event.entity;
        if (!NeuralAttachmentClientState.isAttached(entity.getEntityId()) || entity.isDead) {
            return;
        }
        if (entity.isInvisible()) {
            return;
        }
        ModelBase mainModel = mainModel(event.renderer);
        ModelRenderer head = findHeadRenderer(mainModel);
        float[] mapping = headBoxMappingPixels(head);
        if (mainModel == null || head == null || mapping == null) {
            return;
        }
        float partialTicks = partialTicks();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(1.0F, 1.0F);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(ModelNeuralInterface.TEXTURE);

            float bodyYaw = interpolateAngle(entity.prevRenderYawOffset, entity.renderYawOffset, partialTicks);
            renderLivingAt(event.renderer, entity, event.x, event.y, event.z);
            float rotationFloat = handleRotationFloat(event.renderer, entity, partialTicks);
            rotateCorpse(event.renderer, entity, rotationFloat, bodyYaw, partialTicks);
            GL11.glScalef(-1.0F, -1.0F, 1.0F);
            preRenderCallback(event.renderer, entity, partialTicks);
            GL11.glTranslatef(0.0F, -24.0F * MODEL_SCALE - 0.0078125F, 0.0F);
            applyModelChildHeadTransform(entity, mainModel);
            float[] adjustment = headMountAdjustmentPixels(mainModel, mapping);
            applyHeadTransform(head, mapping, adjustment);

            ModelNeuralInterface model = ModelNeuralInterface.get();
            model.isSneak = false;
            model.isRiding = false;
            model.isChild = false;
            model.onGround = 0.0F;
            // Head pivot/rotation is applied above from the live target model; keep the shared model's own
            // headwear rotation at zero and pass null entity so no worn-player sneak offset is added.
            model.render(null, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, MODEL_SCALE);
        } catch (RuntimeException e) {
            com.mrfuzzihead.fuzziperipherals.FuzziPeripherals.LOG.warn(
                "Mob Neural Interface rendering failed for {}",
                entity.getClass()
                    .getName(),
                e);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        NeuralAttachmentClientState.clear();
    }

    /**
     * Finds the live head renderer for the standard vanilla mob model families. Fallback reflection covers custom
     * models with a head-named field or a "head" renderer box name.
     */
    static ModelRenderer findHeadRenderer(ModelBase model) {
        if (model == null) {
            return null;
        }
        if (model instanceof ModelBiped) {
            return ((ModelBiped) model).bipedHead;
        }
        if (model instanceof ModelQuadruped) {
            return ((ModelQuadruped) model).head;
        }
        if (model instanceof ModelChicken) {
            return ((ModelChicken) model).head;
        }
        if (model instanceof ModelCreeper) {
            return ((ModelCreeper) model).head;
        }
        if (model instanceof ModelWolf) {
            return ((ModelWolf) model).wolfHeadMain;
        }
        if (model instanceof ModelVillager) {
            return ((ModelVillager) model).villagerHead;
        }
        if (model instanceof ModelSpider) {
            return ((ModelSpider) model).spiderHead;
        }
        if (model instanceof ModelIronGolem) {
            return ((ModelIronGolem) model).ironGolemHead;
        }
        if (model instanceof ModelSnowMan) {
            return ((ModelSnowMan) model).head;
        }
        if (model.boxList != null) {
            for (ModelRenderer renderer : model.boxList) {
                if (renderer != null && renderer.boxName != null && "head".equalsIgnoreCase(renderer.boxName)) {
                    return renderer;
                }
            }
        }
        for (Class<?> type = model.getClass(); type != null && type != ModelBase.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!ModelRenderer.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                String name = field.getName()
                    .toLowerCase(Locale.ENGLISH);
                boolean namedHead = name.contains("head") && !name.contains("wear") && !name.contains("hat");
                boolean horseHeadField = "field_110709_a".equals(field.getName());
                if (!namedHead && !horseHeadField) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object value = field.get(model);
                    if (value instanceof ModelRenderer) {
                        return (ModelRenderer) value;
                    }
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // Try the next model field/class.
                }
            }
        }
        return null;
    }

    /**
     * Returns the primary head box mapping in model pixel units:
     * {@code [minX, minY, minZ, scaleX, scaleY, scaleZ]}. Shared interface geometry is authored against the
     * standard biped head box {@code [-4,-8,-4] .. [4,0,4]}; mapping each axis into the target box preserves the
     * interface's relative placement on any sized head.
     */
    static float[] headBoxMappingPixels(ModelRenderer head) {
        if (head == null || head.cubeList == null || head.cubeList.isEmpty()) {
            return null;
        }
        ModelBox box = head.cubeList.get(0);
        if (box == null) {
            return null;
        }
        float width = box.posX2 - box.posX1;
        float height = box.posY2 - box.posY1;
        float depth = box.posZ2 - box.posZ1;
        if (width <= 0.0F || height <= 0.0F || depth <= 0.0F) {
            return null;
        }
        return new float[] { box.posX1, box.posY1, box.posZ1, width / SHARED_WIDTH, height / SHARED_HEIGHT,
            depth / SHARED_DEPTH };
    }

    static float[] headRotationDegrees(ModelRenderer head) {
        if (head == null) {
            return new float[] { 0.0F, 0.0F, 0.0F };
        }
        return new float[] { head.rotateAngleZ * RAD_TO_DEG, head.rotateAngleY * RAD_TO_DEG,
            head.rotateAngleX * RAD_TO_DEG };
    }

    /**
     * Target-head-local pixel adjustment after head-box mapping. The chicken's bill/chin protrude in front of its
     * head box; without moving the shared front plate beyond that bill, the beak hides the lens and leaves only a
     * sliver of the side panel visible.
     */
    static float[] headMountAdjustmentPixels(ModelBase mainModel, float[] mapping) {
        float[] adjustment = new float[] { 0.0F, 0.0F, 0.0F };
        if (!(mainModel instanceof ModelChicken) || mapping == null) {
            return adjustment;
        }
        ModelChicken chicken = (ModelChicken) mainModel;
        float frontMostPart = minimumBoxZ(chicken.bill, mapping[2]);
        frontMostPart = Math.min(frontMostPart, minimumBoxZ(chicken.chin, mapping[2]));
        float interfaceFront = mapping[2] + (SHARED_INTERFACE_FRONT_Z - SHARED_MIN_Z) * mapping[5];
        adjustment[2] = frontMostPart - 0.75F - interfaceFront;
        return adjustment;
    }

    private static float minimumBoxZ(ModelRenderer renderer, float fallback) {
        if (renderer == null || renderer.cubeList == null
            || renderer.cubeList.isEmpty()
            || renderer.cubeList.get(0) == null) {
            return fallback;
        }
        return renderer.cubeList.get(0).posZ1;
    }

    private static void applyHeadTransform(ModelRenderer head, float[] mapping, float[] adjustment) {
        GL11.glTranslatef(
            head.rotationPointX * MODEL_SCALE,
            head.rotationPointY * MODEL_SCALE,
            head.rotationPointZ * MODEL_SCALE);
        float[] rotation = headRotationDegrees(head);
        if (rotation[0] != 0.0F) {
            GL11.glRotatef(rotation[0], 0.0F, 0.0F, 1.0F);
        }
        if (rotation[1] != 0.0F) {
            GL11.glRotatef(rotation[1], 0.0F, 1.0F, 0.0F);
        }
        if (rotation[2] != 0.0F) {
            GL11.glRotatef(rotation[2], 1.0F, 0.0F, 0.0F);
        }
        GL11.glTranslatef(adjustment[0] * MODEL_SCALE, adjustment[1] * MODEL_SCALE, adjustment[2] * MODEL_SCALE);
        GL11.glTranslatef(mapping[0] * MODEL_SCALE, mapping[1] * MODEL_SCALE, mapping[2] * MODEL_SCALE);
        GL11.glScalef(mapping[3], mapping[4], mapping[5]);
        GL11.glTranslatef(-SHARED_MIN_X * MODEL_SCALE, -SHARED_MIN_Y * MODEL_SCALE, -SHARED_MIN_Z * MODEL_SCALE);
    }

    private static void applyModelChildHeadTransform(EntityLivingBase entity, ModelBase mainModel) {
        if (!entity.isChild()) {
            return;
        }
        if (mainModel instanceof ModelBiped) {
            GL11.glScalef(1.5F / 2.0F, 1.5F / 2.0F, 1.5F / 2.0F);
            GL11.glTranslatef(0.0F, 16.0F * MODEL_SCALE, 0.0F);
        } else if (mainModel instanceof ModelQuadruped) {
            float yOffset = readFloatField(mainModel, "field_78145_g", 8.0F);
            float zOffset = readFloatField(mainModel, "field_78151_h", 4.0F);
            GL11.glTranslatef(0.0F, yOffset * MODEL_SCALE, zOffset * MODEL_SCALE);
        }
    }

    private static float readFloatField(Object target, String name, float fallback) {
        for (Class<?> type = target.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.getFloat(target);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Fall back to the default offset.
            }
        }
        return fallback;
    }

    private static ModelBase mainModel(Object renderer) {
        if (renderer == null) {
            return null;
        }
        for (Class<?> type = renderer.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!ModelBase.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                String name = field.getName();
                if (!"mainModel".equals(name) && !"field_77045_g".equals(name)) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object value = field.get(renderer);
                    if (value instanceof ModelBase) {
                        return (ModelBase) value;
                    }
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // Try the next field in the renderer hierarchy.
                }
            }
        }
        for (Class<?> type = renderer.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!ModelBase.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object value = field.get(renderer);
                    if (value instanceof ModelBase) {
                        return (ModelBase) value;
                    }
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // Try the next field in the renderer hierarchy.
                }
            }
        }
        return null;
    }

    private static void renderLivingAt(Object renderer, EntityLivingBase entity, double x, double y, double z) {
        Method method = findEntityMethod(
            renderer,
            entity,
            new String[] { "renderLivingAt", "func_77039_a" },
            double.class,
            double.class,
            double.class);
        if (method != null) {
            try {
                method.invoke(renderer, entity, Double.valueOf(x), Double.valueOf(y), Double.valueOf(z));
                return;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Fall back to the default translation.
            }
        }
        GL11.glTranslated(x, y, z);
    }

    private static float handleRotationFloat(Object renderer, EntityLivingBase entity, float partialTicks) {
        Method method = findEntityMethod(
            renderer,
            entity,
            new String[] { "handleRotationFloat", "func_77044_a" },
            float.class);
        if (method != null) {
            try {
                Object result = method.invoke(renderer, entity, Float.valueOf(partialTicks));
                if (result instanceof Number) {
                    return ((Number) result).floatValue();
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Fall back to the default rotation float.
            }
        }
        return entity.ticksExisted + partialTicks;
    }

    private static void rotateCorpse(Object renderer, EntityLivingBase entity, float rotationFloat, float bodyYaw,
        float partialTicks) {
        Method method = findEntityMethod(
            renderer,
            entity,
            new String[] { "rotateCorpse", "func_77043_a" },
            float.class,
            float.class,
            float.class);
        if (method != null) {
            try {
                method.invoke(
                    renderer,
                    entity,
                    Float.valueOf(rotationFloat),
                    Float.valueOf(bodyYaw),
                    Float.valueOf(partialTicks));
                return;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Fall back to the default body rotation.
            }
        }
        GL11.glRotatef(180.0F - bodyYaw, 0.0F, 1.0F, 0.0F);
    }

    private static void preRenderCallback(Object renderer, EntityLivingBase entity, float partialTicks) {
        Method method = findEntityMethod(
            renderer,
            entity,
            new String[] { "preRenderCallback", "func_77041_b" },
            float.class);
        if (method != null) {
            try {
                method.invoke(renderer, entity, Float.valueOf(partialTicks));
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // No model-specific pre-render transform.
            }
        }
    }

    private static Method findEntityMethod(Object renderer, EntityLivingBase entity, String[] names,
        Class<?>... trailingParameters) {
        if (renderer == null || entity == null || names == null) {
            return null;
        }
        for (Class<?> type = renderer.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.getParameterTypes().length != trailingParameters.length + 1) {
                    continue;
                }
                if (!matchesName(method.getName(), names)) {
                    continue;
                }
                Class<?>[] parameters = method.getParameterTypes();
                if (!parameters[0].isInstance(entity)) {
                    continue;
                }
                boolean matches = true;
                for (int i = 0; i < trailingParameters.length; i++) {
                    if (parameters[i + 1] != trailingParameters[i]) {
                        matches = false;
                        break;
                    }
                }
                if (matches) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        return null;
    }

    private static boolean matchesName(String methodName, String[] candidates) {
        for (String candidate : candidates) {
            if (candidate.equals(methodName)) {
                return true;
            }
        }
        return false;
    }

    private static float partialTicks() {
        try {
            Minecraft minecraft = Minecraft.getMinecraft();
            if (minecraft != null) {
                Timer timer = cpw.mods.fml.relauncher.ReflectionHelper
                    .getPrivateValue(Minecraft.class, minecraft, "timer", "field_71428_T");
                if (timer != null) {
                    return timer.renderPartialTicks;
                }
            }
        } catch (RuntimeException ignored) {
            // Use a zero partial tick when no client timer is available.
        }
        return 0.0F;
    }

    private static float interpolateAngle(float previous, float current, float partialTicks) {
        float delta = current - previous;
        while (delta < -180.0F) {
            delta += 360.0F;
        }
        while (delta >= 180.0F) {
            delta -= 360.0F;
        }
        return previous + delta * partialTicks;
    }
}
