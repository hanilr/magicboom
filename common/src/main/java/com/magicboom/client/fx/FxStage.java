package com.magicboom.client.fx;

import com.magicboom.MagicBoom;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * The mod's own effect engine. The whole of it is one invisible particle: the particle engine of
 * both loaders ticks and draws it, and it ticks and draws every spell effect with its own textures
 * ({@code tools/fx_atlas.py}), blending and geometry. Nothing of vanilla's particles is used.
 */
public final class FxStage extends Particle {
    /** Cells of {@code fx/glow.png} (additive light), in sheet order. */
    public enum Tex {
        GLOW, SPARK, FLAME_A, FLAME_B, RING, SIGIL_A, SIGIL_B, RUNE_A, RUNE_B, STAR, CRACK, FLAKE, SHARD, HAZE, RUNE_C,
        // Cells of fx/soft.png (matter, normal blending), in sheet order.
        SMOKE_A(true, 0), SMOKE_B(true, 1), ROCK_A(true, 2), ROCK_B(true, 3), LEAF(true, 4), DROP(true, 5), CRYSTAL(true, 6),
        SNOW(true, 7), SCORCH(true, 8), BLOT(true, 9), MIST(true, 10), GLYPH_A(true, 11), GLYPH_B(true, 12), GLYPH_C(true, 13), RIM(true, 14);

        final boolean matter;
        final int cell;

        Tex() {
            this.matter = false;
            this.cell = ordinal();
        }

        Tex(boolean matter, int cell) {
            this.matter = matter;
            this.cell = cell;
        }
    }

    /** How a sprite faces: to the camera, along its motion, or flat on the ground. */
    public enum Face { CAMERA, STREAK, GROUND }

    /** One drawn thing. Positions are in world space; the stage subtracts the camera. */
    public abstract static class Element {
        int age;
        int life = 20;

        /** Returns false when the element is finished. */
        boolean tick(ClientLevel level) {
            return ++age < life;
        }

        void draw(Batch glow, Batch soft, View view, float partial) {
        }
    }

    /** A textured quad that moves, grows, turns and fades. Set up with the chain methods. */
    public static final class Sprite extends Element {
        private final Tex tex;
        private Vec3 pos;
        private Vec3 old;
        private Vec3 motion = Vec3.ZERO;
        private Face face = Face.CAMERA;
        private float from = 0.3F;
        private float to = 0.3F;
        private int rgb = 0xFFFFFF;
        private int rgbEnd = 0xFFFFFF;
        private float alpha = 1.0F;
        private float drag = 0.96F;
        private float gravity;
        private float roll;
        private float spin;
        private float stretch = 6.0F;
        private float fadeIn = 0.1F;
        private int delay;
        private boolean bounce;

        Sprite(Tex tex, Vec3 pos) {
            this.tex = tex;
            this.pos = pos;
            this.old = pos;
        }

        public Sprite motion(Vec3 value) {
            motion = value;
            return this;
        }

        public Sprite size(double start, double end) {
            from = (float) start;
            to = (float) end;
            return this;
        }

        public Sprite color(int start, int end) {
            rgb = start;
            rgbEnd = end;
            return this;
        }

        public Sprite color(int value) {
            return color(value, value);
        }

        public Sprite alpha(double value) {
            alpha = (float) value;
            return this;
        }

        public Sprite life(int ticks) {
            life = Math.max(1, ticks);
            return this;
        }

        public Sprite delay(int ticks) {
            delay = ticks;
            return this;
        }

        public Sprite drag(double value) {
            drag = (float) value;
            return this;
        }

        public Sprite gravity(double value) {
            gravity = (float) value;
            return this;
        }

        public Sprite roll(double start, double perTick) {
            roll = (float) start;
            spin = (float) perTick;
            return this;
        }

        public Sprite streak(double length) {
            face = Face.STREAK;
            stretch = (float) length;
            return this;
        }

        public Sprite ground() {
            face = Face.GROUND;
            return this;
        }

        public Sprite fadeIn(double share) {
            fadeIn = (float) share;
            return this;
        }

        /** Falls onto blocks and skips off them instead of passing through. */
        public Sprite bounce() {
            bounce = true;
            return this;
        }

        @Override
        boolean tick(ClientLevel level) {
            if (delay > 0) {
                delay--;
                return true;
            }
            old = pos;
            Vec3 next = pos.add(motion);
            if (bounce && !level.getBlockState(net.minecraft.core.BlockPos.containing(next))
                    .getCollisionShape(level, net.minecraft.core.BlockPos.containing(next)).isEmpty()) {
                motion = new Vec3(motion.x * 0.5, Math.abs(motion.y) * 0.3, motion.z * 0.5);
                next = pos;
            }
            pos = next;
            motion = motion.scale(drag).add(0.0, -gravity, 0.0);
            roll += spin;
            return ++age < life;
        }

        @Override
        void draw(Batch glow, Batch soft, View view, float partial) {
            if (delay > 0) {
                return;
            }
            float t = Math.min(1.0F, (age + partial) / life);
            float shown = alpha * (t < fadeIn ? t / fadeIn : 1.0F - (float) Math.pow((t - fadeIn) / (1.0F - fadeIn), 2.0));
            if (shown <= 0.01F) {
                return;
            }
            float size = (from + (to - from) * (1.0F - (1.0F - t) * (1.0F - t))) * (face == Face.GROUND ? 1.0F : 1.35F);
            int color = mix(rgb, rgbEnd, t);
            Vector3f c = view.relative(old.lerp(pos, partial));
            Vector3f right;
            Vector3f up;
            if (face == Face.GROUND) {
                float angle = roll;
                right = new Vector3f((float) Math.cos(angle) * size, 0.0F, (float) Math.sin(angle) * size);
                up = new Vector3f((float) -Math.sin(angle) * size, 0.0F, (float) Math.cos(angle) * size);
            } else if (face == Face.STREAK && motion.lengthSqr() > 1.0E-6) {
                Vector3f along = new Vector3f((float) motion.x, (float) motion.y, (float) motion.z).normalize();
                right = new Vector3f(along).cross(c).normalize().mul(size);
                up = along.mul(size * stretch);
            } else {
                float cos = (float) Math.cos(roll) * size;
                float sin = (float) Math.sin(roll) * size;
                right = new Vector3f(view.right).mul(cos).add(new Vector3f(view.up).mul(sin));
                up = new Vector3f(view.up).mul(cos).sub(new Vector3f(view.right).mul(sin));
            }
            (tex.matter ? soft : glow).quad(c, right, up, tex.cell, color, shown);
        }
    }

    /**
     * A camera-facing band through points: beams and tethers when still, lightning when its points
     * jump every tick.
     */
    public static final class Ribbon extends Element {
        private final java.util.function.Supplier<Vec3> start;
        private final java.util.function.Supplier<Vec3> end;
        private final float width;
        private final int rgb;
        private final float jag;
        private final float wave;
        private final long seed;

        Ribbon(java.util.function.Supplier<Vec3> start, java.util.function.Supplier<Vec3> end, double width, int rgb, int life,
               double jag, double wave, long seed) {
            this.start = start;
            this.end = end;
            // Thin bands vanish a few blocks away, so every band is drawn broader than asked.
            this.width = (float) width * 1.9F;
            this.rgb = rgb;
            this.life = life;
            this.jag = (float) jag;
            this.wave = (float) wave;
            this.seed = seed;
        }

        @Override
        void draw(Batch glow, Batch soft, View view, float partial) {
            Vec3 a = start.get();
            Vec3 b = end.get();
            Vec3 along = b.subtract(a);
            double length = along.length();
            if (length < 0.05) {
                return;
            }
            float t = Math.min(1.0F, (age + partial) / life);
            float shown = 1.0F - t * t;
            int segments = Math.max(4, (int) Math.min(48, length * 3));
            Vec3 side = along.cross(new Vec3(0, 1, 0));
            if (side.lengthSqr() < 1.0E-4) {
                side = new Vec3(1, 0, 0);
            }
            side = side.normalize();
            Vec3 lift = side.cross(along).normalize();
            java.util.Random random = new java.util.Random(seed + age / 2 * 31L);
            Vector3f previous = view.relative(a);
            float before = 0.4F;
            for (int i = 1; i <= segments; i++) {
                double s = (double) i / segments;
                double envelope = Math.sin(Math.PI * s);
                Vec3 point = a.add(along.scale(s));
                if (jag > 0 && i < segments) {
                    point = point.add(side.scale((random.nextDouble() - 0.5) * jag)).add(lift.scale((random.nextDouble() - 0.5) * jag));
                }
                if (wave > 0) {
                    double phase = s * length * 2.2 - (age + partial) * 0.7;
                    point = point.add(side.scale(Math.sin(phase) * wave * envelope)).add(lift.scale(Math.cos(phase) * wave * envelope));
                }
                Vector3f next = view.relative(point);
                float here = (float) (0.4 + 0.6 * Math.sqrt(envelope));
                // A wide soft halo in the colour with a thin white-hot core on top.
                glow.band(previous, next, width * 3.2F * before, width * 3.2F * here, Tex.GLOW.cell, rgb, shown * 0.55F);
                glow.band(previous, next, width * before, width * here, Tex.GLOW.cell, mix(rgb, 0xFFFFFF, 0.75F), shown);
                previous = next;
                before = here;
            }
        }
    }

    /** A sphere of light around a moving point: wards and sanctuaries. Bright at the rim. */
    public static final class Shell extends Element {
        private final java.util.function.Supplier<Vec3> centre;
        private final float radius;
        private final int rgb;
        private final boolean half;

        Shell(java.util.function.Supplier<Vec3> centre, double radius, int rgb, int life, boolean half) {
            this.centre = centre;
            this.radius = (float) radius;
            this.rgb = rgb;
            this.life = life;
            this.half = half;
        }

        @Override
        void draw(Batch glow, Batch soft, View view, float partial) {
            float now = age + partial;
            float shown = Math.min(1.0F, now / 8.0F) * Math.min(1.0F, (life - now) / 12.0F);
            if (shown <= 0.01F) {
                return;
            }
            float grow = radius * Math.min(1.0F, 0.6F + now / 20.0F);
            Vector3f c = view.relative(centre.get());
            // The camera inside the sphere sees only a faint film.
            float inside = c.length() < grow ? 0.3F : 1.0F;
            int around = 28;
            int rows = half ? 7 : 14;
            for (int row = 0; row < rows; row++) {
                for (int i = 0; i < around; i++) {
                    Vector3f[] p = new Vector3f[4];
                    float[] a = new float[4];
                    for (int k = 0; k < 4; k++) {
                        int j = i + (k == 1 || k == 2 ? 1 : 0);
                        int r = row + (k >= 2 ? 1 : 0);
                        double lat = (half ? 0.0 : -Math.PI / 2) + Math.PI / 14 * r;
                        double lon = Math.PI * 2 / around * j;
                        Vector3f n = new Vector3f((float) (Math.cos(lat) * Math.cos(lon)), (float) Math.sin(lat),
                                (float) (Math.cos(lat) * Math.sin(lon)));
                        p[k] = new Vector3f(n).mul(grow).add(c);
                        float facing = Math.abs(n.dot(new Vector3f(p[k]).normalize()));
                        float shimmer = 0.75F + 0.25F * (float) Math.sin(lat * 9 + lon * 6 + now * 0.25);
                        a[k] = (0.04F + 0.5F * (float) Math.pow(1.0F - facing, 3.0)) * shimmer * shown * inside;
                    }
                    // Sample the flat middle of the glow cell, so only the vertex colours shade it.
                    for (int k = 0; k < 4; k++) {
                        glow.vertex(p[k], Tex.GLOW.cell, 0.5F, 0.5F, rgb, a[k]);
                    }
                }
            }
        }
    }

    /** Runs code every tick for a while: emitters, auras and orbits. */
    public static final class Emitter extends Element {
        private final IntConsumer action;

        Emitter(int life, IntConsumer action) {
            this.life = life;
            this.action = action;
        }

        @Override
        boolean tick(ClientLevel level) {
            action.accept(age);
            return super.tick(level);
        }
    }

    /** The camera's place and axes for this frame. */
    static final class View {
        final Vec3 eye;
        final Vector3f right;
        final Vector3f up;

        View(Camera camera) {
            eye = camera.getPosition();
            right = camera.rotation().transform(new Vector3f(1, 0, 0));
            up = camera.rotation().transform(new Vector3f(0, 1, 0));
        }

        Vector3f relative(Vec3 world) {
            return new Vector3f((float) (world.x - eye.x), (float) (world.y - eye.y), (float) (world.z - eye.z));
        }
    }

    /** Quads of one sheet. Light adds its colour, so its fade goes into the colour. */
    static final class Batch {
        private final BufferBuilder buffer;
        private final boolean additive;

        Batch(ByteBufferBuilder bytes, boolean additive) {
            this.buffer = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            this.additive = additive;
        }

        void vertex(Vector3f p, int cell, float u, float v, int rgb, float alpha) {
            float a = Math.max(0.0F, Math.min(1.0F, alpha));
            float scale = additive ? a : 1.0F;
            buffer.addVertex(p.x, p.y, p.z)
                    .setUv((cell % 4 + u) / 4.0F, (cell / 4 + v) / 4.0F)
                    .setColor((rgb >> 16 & 255) / 255.0F * scale, (rgb >> 8 & 255) / 255.0F * scale, (rgb & 255) / 255.0F * scale,
                            additive ? 1.0F : a);
        }

        void quad(Vector3f c, Vector3f right, Vector3f up, int cell, int rgb, float alpha) {
            vertex(new Vector3f(c).sub(right).sub(up), cell, 0.004F, 0.996F, rgb, alpha);
            vertex(new Vector3f(c).sub(right).add(up), cell, 0.004F, 0.004F, rgb, alpha);
            vertex(new Vector3f(c).add(right).add(up), cell, 0.996F, 0.004F, rgb, alpha);
            vertex(new Vector3f(c).add(right).sub(up), cell, 0.996F, 0.996F, rgb, alpha);
        }

        /** A strip from a to b, soft across its width. */
        void band(Vector3f a, Vector3f b, float widthA, float widthB, int cell, int rgb, float alpha) {
            Vector3f side = new Vector3f(b).sub(a).cross(a);
            if (side.lengthSquared() < 1.0E-10F) {
                return;
            }
            side.normalize();
            Vector3f sa = new Vector3f(side).mul(widthA);
            Vector3f sb = new Vector3f(side).mul(widthB);
            vertex(new Vector3f(a).sub(sa), cell, 0.05F, 0.5F, rgb, alpha);
            vertex(new Vector3f(a).add(sa), cell, 0.95F, 0.5F, rgb, alpha);
            vertex(new Vector3f(b).add(sb), cell, 0.95F, 0.5F, rgb, alpha);
            vertex(new Vector3f(b).sub(sb), cell, 0.05F, 0.5F, rgb, alpha);
        }
    }

    private static final ResourceLocation GLOW_SHEET = MagicBoom.id("textures/fx/glow.png");
    private static final ResourceLocation SOFT_SHEET = MagicBoom.id("textures/fx/soft.png");
    private static final int MAX_ELEMENTS = 6000;

    private static FxStage current;
    private static ByteBufferBuilder glowBytes;
    private static ByteBufferBuilder softBytes;

    private final List<Element> elements = new ArrayList<>();
    private final List<Element> added = new ArrayList<>();

    private FxStage(ClientLevel level) {
        super(level, 0.0, 0.0, 0.0);
        this.lifetime = Integer.MAX_VALUE;
        // NeoForge culls particles by their box; the stage is everywhere.
        setBoundingBox(new AABB(-3.0E7, -2048, -3.0E7, 3.0E7, 2048, 3.0E7));
    }

    /** Puts an element on the stage of the level being played; nothing happens outside a world. */
    static void add(Element element) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        if (current == null || !current.isAlive() || current.level != minecraft.level) {
            current = new FxStage(minecraft.level);
            minecraft.particleEngine.add(current);
        }
        if (current.elements.size() + current.added.size() < MAX_ELEMENTS) {
            current.added.add(element);
        }
    }

    @Override
    public void tick() {
        elements.addAll(added);
        added.clear();
        // Emitters add while ticking, so new elements wait in their own list.
        for (Iterator<Element> iterator = elements.iterator(); iterator.hasNext(); ) {
            if (!iterator.next().tick(level)) {
                iterator.remove();
            }
        }
    }

    @Override
    public void render(VertexConsumer unused, Camera camera, float partial) {
        if (elements.isEmpty()) {
            return;
        }
        if (glowBytes == null) {
            glowBytes = new ByteBufferBuilder(1 << 20);
            softBytes = new ByteBufferBuilder(1 << 18);
        }
        View view = new View(camera);
        Batch glow = new Batch(glowBytes, true);
        Batch soft = new Batch(softBytes, false);
        for (Element element : elements) {
            element.draw(glow, soft, view, partial);
        }

        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        // Matter first, so light shines over smoke.
        RenderSystem.defaultBlendFunc();
        upload(soft, SOFT_SHEET);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        upload(glow, GLOW_SHEET);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private static void upload(Batch batch, ResourceLocation sheet) {
        MeshData mesh = batch.buffer.build();
        if (mesh == null) {
            return;
        }
        Minecraft.getInstance().getTextureManager().getTexture(sheet).setFilter(true, false);
        RenderSystem.setShaderTexture(0, sheet);
        BufferUploader.drawWithShader(mesh);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.CUSTOM;
    }

    static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }
}
