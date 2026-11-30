package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.entity.ModEntities;
import com.magicboom.npc.KeeperEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * The one piece of a black shrine: the {@code magicboom:black_shrine} template, turned by the
 * shrine's rotation about its origin. Its {@code magicboom:keeper} data marker becomes the Keeper,
 * who is told his shrine's origin and rotation.
 */
public final class BlackShrinePiece extends TemplateStructurePiece {
    public static final ResourceLocation TEMPLATE = MagicBoom.id("black_shrine");
    public static final String KEEPER_MARKER = "magicboom:keeper";
    private static final String ROTATION = "Rot";

    public BlackShrinePiece(StructureTemplateManager templates, BlockPos origin, Rotation rotation) {
        super(ModStructures.BLACK_SHRINE_PIECE.get(), 0, templates, TEMPLATE, TEMPLATE.toString(), settings(rotation), origin);
    }

    public BlackShrinePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.BLACK_SHRINE_PIECE.get(), tag, context.structureTemplateManager(),
                id -> settings(rotation(tag.getString(ROTATION))));
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setMirror(Mirror.NONE);
    }

    private static Rotation rotation(String name) {
        for (Rotation rotation : Rotation.values()) {
            if (rotation.name().equals(name)) {
                return rotation;
            }
        }
        return Rotation.NONE;
    }

    public BlockPos origin() {
        return templatePosition;
    }

    public Rotation rotation() {
        return placeSettings.getRotation();
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString(ROTATION, placeSettings.getRotation().name());
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
        // The piece is placed once per chunk it touches. Vanilla already passes only the markers
        // inside that chunk's box; the check keeps a shrine across chunks at one Keeper even if
        // that ever changes.
        if (!box.isInside(pos)) {
            return;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        if (!KEEPER_MARKER.equals(name)) {
            return;
        }
        KeeperEntity keeper = ModEntities.KEEPER.get().create(level.getLevel());
        if (keeper == null) {
            return;
        }
        keeper.setShrine(templatePosition, placeSettings.getRotation());
        // He faces the open side, toward whoever walks in.
        float yaw = placeSettings.getRotation().rotate(net.minecraft.core.Direction.SOUTH).toYRot();
        keeper.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0F);
        keeper.setYHeadRot(yaw);
        level.addFreshEntityWithPassengers(keeper);
    }
}
