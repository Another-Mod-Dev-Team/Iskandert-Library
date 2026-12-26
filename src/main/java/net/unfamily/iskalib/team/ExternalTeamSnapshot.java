package net.unfamily.iskalib.team;

import java.util.Set;
import java.util.UUID;

/**
 * Provider-agnostic team snapshot used to sync shop teams and team stages.
 *
 * @param teamKey stable key (usually a UUID string from the external system)
 * @param displayName user-visible name
 * @param ownerId team owner / leader
 * @param members all members including the owner
 * @param assistants officers / assistants excluding the owner
 */
public record ExternalTeamSnapshot(
        String teamKey,
        String displayName,
        UUID ownerId,
        Set<UUID> members,
        Set<UUID> assistants
) {}
