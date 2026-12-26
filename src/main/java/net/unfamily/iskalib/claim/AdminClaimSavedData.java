package net.unfamily.iskalib.claim;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AdminClaimSavedData extends SavedData {
    private static final String DATA_NAME = "iska_lib_admin_claims";
    private static final SavedDataType<AdminClaimSavedData> TYPE = new SavedDataType<>(
            Identifier.parse(DATA_NAME),
            ignored -> new AdminClaimSavedData(),
            ignored -> CompoundTag.CODEC.xmap(AdminClaimSavedData::fromTag, AdminClaimSavedData::toTag));

    private final Map<String, AdminClaim> claims = new LinkedHashMap<>();

    public static AdminClaimSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public Collection<AdminClaim> all() {
        return List.copyOf(claims.values());
    }

    public AdminClaim get(String id) {
        return claims.get(id);
    }

    public void put(AdminClaim claim) {
        claims.put(claim.id(), claim);
        setDirty();
    }

    public boolean remove(String id) {
        AdminClaim removed = claims.remove(id);
        if (removed != null) {
            setDirty();
            return true;
        }
        return false;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (AdminClaim claim : claims.values()) {
            list.add(claim.toTag());
        }
        tag.put("claims", list);
        return tag;
    }

    public static AdminClaimSavedData fromTag(CompoundTag tag) {
        AdminClaimSavedData data = new AdminClaimSavedData();
        ListTag list = tag.getListOrEmpty("claims");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i).orElse(null);
            if (entry == null) {
                continue;
            }
            AdminClaim claim = AdminClaim.fromTag(entry);
            if (claim.id() != null && !claim.id().isBlank()) {
                data.claims.put(claim.id(), claim);
            }
        }
        return data;
    }

    public List<AdminClaim> matching(Identifier dimension, net.minecraft.core.BlockPos pos) {
        List<AdminClaim> out = new ArrayList<>();
        for (AdminClaim claim : claims.values()) {
            if (claim.contains(dimension, pos)) {
                out.add(claim);
            }
        }
        return out;
    }
}
