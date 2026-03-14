package redis.dto;

import java.util.HashSet;
import java.util.Set;

public class RedisInstance {

    private RedisInstance() {
        //
    }

    private static class InfoSingletonHelper {
        private static final RedisInstance INSTANCE = new RedisInstance();
    }

    public static RedisInstance getInstance() {
        return InfoSingletonHelper.INSTANCE;
    }

    private String role;
    private String masterReplicationId;
    private Integer masterReplOffset = 0;
    private final Set<Integer> replicaPorts = new HashSet<>();
    private boolean isMaster;

    public String getRole() {
        return role;
    }

    public String getMasterReplicationId() {
        return masterReplicationId;
    }

    public Integer getMasterReplOffset() {
        return masterReplOffset;
    }

    public RedisInstance setRole(String role) {
        this.role = role;
        return this;
    }

    public RedisInstance setMasterReplicationId(String masterReplicationId) {
        this.masterReplicationId = masterReplicationId;
        return this;
    }

    public RedisInstance setMasterReplOffset(Integer masterReplOffset) {
        this.masterReplOffset = masterReplOffset;
        return this;
    }

    public void addReplicaPort(Integer replicaPort) {
        this.replicaPorts.add(replicaPort);
    }

    public Set<Integer> getReplicaPorts() {
        return replicaPorts;
    }

    public boolean isMaster() {
        return this.role != null && this.role.equalsIgnoreCase("master");
    }

    @Override
    public String toString() {
        return "# Replication" + '\n' +
                "role:" + role + '\n' +
                "master_replid:" + masterReplicationId + '\n' +
                "master_repl_offset:" + masterReplOffset;
    }
}
