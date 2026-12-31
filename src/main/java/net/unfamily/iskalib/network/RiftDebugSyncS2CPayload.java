package net.unfamily.iskalib.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.unfamily.iskalib.IskaLib;
import net.unfamily.iskalib.rift.RiftDebugPose;

/** Full snapshot of debug rift poses for the client test renderer. */
public record RiftDebugSyncS2CPayload(List<RiftDebugPose> rifts) implements CustomPacketPayload {
    public static final Type<RiftDebugSyncS2CPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(IskaLib.MOD_ID, "rift_debug_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RiftDebugPose> POSE_CODEC = StreamCodec.of(
            (buf, pose) -> {
                buf.writeUtf(pose.dimension());
                buf.writeDouble(pose.x());
                buf.writeDouble(pose.y());
                buf.writeDouble(pose.z());
                buf.writeFloat(pose.yaw());
                buf.writeFloat(pose.corruption());
            },
            buf -> new RiftDebugPose(
                    buf.readUtf(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readFloat(),
                    buf.readFloat()));

    public static final StreamCodec<RegistryFriendlyByteBuf, RiftDebugSyncS2CPayload> STREAM_CODEC =
            StreamCodec.composite(
                    POSE_CODEC.apply(ByteBufCodecs.list()),
                    RiftDebugSyncS2CPayload::rifts,
                    RiftDebugSyncS2CPayload::new);

    public static RiftDebugSyncS2CPayload fromStore(List<RiftDebugPose> poses) {
        return new RiftDebugSyncS2CPayload(List.copyOf(new ArrayList<>(poses)));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
