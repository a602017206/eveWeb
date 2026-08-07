package com.starsea.structure.service;

import com.starsea.structure.hull.StructureAnchorService;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 建筑 ACL：战役中拒绝降权踢人（简化为冻结变更）。 */
public class StructureAclService {
    private final StructureAnchorService anchors;
    private final Map<String, Map<String, StructureAclRole>> acl = new ConcurrentHashMap<>();
    private final Map<String, Boolean> frozen = new ConcurrentHashMap<>();

    public StructureAclService(StructureAnchorService anchors) {
        this.anchors = anchors;
    }

    public void ensureOwner(String structureId, String ownerId) {
        anchors.require(structureId);
        acl.computeIfAbsent(structureId, ignored -> new ConcurrentHashMap<>())
                .put(ownerId, StructureAclRole.OWNER);
    }

    public void freeze(String structureId) {
        frozen.put(structureId, true);
    }

    public void setRole(String structureId, String actorId, String targetId, StructureAclRole role, String commandId) {
        anchors.require(structureId);
        if (Boolean.TRUE.equals(frozen.get(structureId))) {
            throw new ServiceRejectedException("ACL_FROZEN", "ACL frozen during campaign");
        }
        Map<String, StructureAclRole> roles = acl.computeIfAbsent(structureId, ignored -> new ConcurrentHashMap<>());
        StructureAclRole actorRole = roles.get(actorId);
        if (actorRole != StructureAclRole.OWNER && actorRole != StructureAclRole.DIRECTOR) {
            throw new ServiceRejectedException("ACL_DENIED", "Actor cannot change ACL");
        }
        roles.put(targetId, role);
    }

    public StructureAclRole roleOf(String structureId, String pilotId) {
        Map<String, StructureAclRole> roles = acl.get(structureId);
        if (roles == null) {
            return null;
        }
        return roles.get(pilotId);
    }
}
