package net.alexthecreator.create_aeronautics_immersive_engines.network;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Server → client: highlight the blocks that keep a multiblock from forming (missing = green, wrong = red). Positions
 * are level positions (inside a ship's plot when the multiblock is on a ship; the client maps them into the world).
 * Empty lists clear the highlight of that controller.
 */
public record MultiblockProblemsPayload(BlockPos controller, List<BlockPos> missing, List<BlockPos> wrong) implements CustomPacketPayload {
    /** Upper bound per list; a structure is at most a few dozen blocks. */
    private static final int MAX = 256;

    public static final Type<MultiblockProblemsPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateAeronauticsImmersiveEngines.MOD_ID, "multiblock_problems"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MultiblockProblemsPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, MultiblockProblemsPayload::controller,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(MAX)), MultiblockProblemsPayload::missing,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(MAX)), MultiblockProblemsPayload::wrong,
            MultiblockProblemsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
