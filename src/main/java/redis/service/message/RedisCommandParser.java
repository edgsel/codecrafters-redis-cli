package redis.service.message;

import redis.dto.RedisInstance;
import redis.service.cache.RedisCacheService;

import java.util.List;

import static redis.util.MessageToRespUtil.toSimpleString;
import static redis.util.MessageToRespUtil.toBulkString;
import static redis.util.MessageToRespUtil.toSimpleError;

public class RedisCommandParser {

    // commands
    private final String PING = "PING";
    private final String ECHO = "ECHO";
    private final String COMMAND = "COMMAND";
    private final String SET = "SET";
    private final String GET = "GET";
    private final String INFO = "INFO";
    private final String REPLCONF = "REPLCONF";
    private final String PSYNC = "PSYNC";
    private final String FULLRESYNC = "FULLRESYNC";

    // arguments
    private final String PX = "PX";
    private final String REPLICATION = "REPLICATION";

    // Singletons
    private final RedisCacheService redisCacheService = RedisCacheService.getInstance();
    private final RedisInstance redisInstance = RedisInstance.getInstance();

    public RedisCommandParser() {
        // empty constructor
    }

    public byte[] parse(List<String> parts) {
        if (parts == null || parts.isEmpty()) {
            return new byte[0];
        }

        return parseParts(parts).getBytes();
    }

    public String parseParts(List<String> parts) {
        if (parts.isEmpty()) {
            return "";
        }

        String command = parts.getFirst().toUpperCase();
        parts = getCommandArguments(parts);

        return switch (command) {
            case PING     -> toSimpleString("PONG");
            case ECHO     -> toEcho(parts);
            case COMMAND  -> toSimpleString("Responding to COMMAND");
            case SET      -> toSet(parts);
            case GET      -> toGet(parts);
            case INFO     -> toInfo(parts);
            case REPLCONF -> toReplConf(parts);
            case PSYNC    -> toFullResync(parts);
            default       -> toSimpleError("Unsupported command: " + command);
        };
    }

    private String toEcho(List<String> arguments) {
        String joined = String.join(" ", arguments);

        return toSimpleString(joined);
    }

    private String toSet(List<String> arguments) {
        return isSetCommandHandledSuccessfully(arguments)
                ? toSimpleString("OK")
                : toSimpleError("SET command failed");
    }

    private boolean isSetCommandHandledSuccessfully(List<String> arguments) {
        return switch (arguments.size()) {
            case 2  ->  handleKeyWithoutOptions(arguments);
            case 4  ->  handleKeyWithExpiryTime(arguments);
            default -> false;
        };
    }

    private String toGet(List<String> arguments) {
        if (arguments.size() != 1) {
            return toSimpleError("ERR wrong number of arguments for 'get' command");
        }

        String key = arguments.getFirst();
        String value = redisCacheService.get(key);

        return value != null ? toBulkString(value) : toBulkString(null);
    }

    private String toInfo(List<String> arguments) {
        if (arguments.isEmpty()) {
            return toBulkString(redisInstance.toString());
        }

        if (arguments.size() > 1) {
            return toSimpleError("Too many arguments for INFO command");
        }

        String infoArgument = arguments.getFirst();

        return switch (infoArgument.toUpperCase()) {
            case REPLICATION -> toBulkString(redisInstance.toString());
            default          -> toSimpleError("Unknown INFO argument: " + infoArgument);
        };
    }

    private String toReplConf(List<String> arguments) {
        if (arguments.contains("listening-port")) {
            String port = arguments.getLast();

            try {
                RedisInstance instance = RedisInstance.getInstance();
                instance.addReplicaPort(Integer.parseInt(port));

                return toSimpleString("OK");
            } catch (NumberFormatException e) {
                String errorMessage = "Failed to parse port: " + port;
                System.err.println(errorMessage);

                return toSimpleError(errorMessage);
            }
        }

        return toSimpleString("OK");
    }

    private String toFullResync(List<String> arguments) {
        int offset = redisInstance.getMasterReplOffset();
        String masterId = redisInstance.getMasterReplicationId();
        String response = String.format("%s %s %s", FULLRESYNC, masterId, offset);

        return toSimpleString(response);
    }

    private List<String> getCommandArguments(List<String> parts) {
        int startIndex = 1;
        return parts.subList(startIndex, parts.size());
    }

    private boolean handleKeyWithoutOptions(List<String> arguments) {
        List<String> keyValue = arguments.subList(0, 2);

        return redisCacheService.add(keyValue.getFirst(), keyValue.getLast(), null);
    }

    private boolean handleKeyWithExpiryTime(List<String> arguments) {
        List<String> keyValue = arguments.subList(0, 2);
        List<String> expiryArguments = arguments.subList(2, 4);
        String expiryCommand = expiryArguments.getFirst().toUpperCase();

        if (!expiryCommand.equals(PX)) {
            System.err.println("Invalid expiry command");
            return false;
        }

        try {
            long expiryTime = Long.parseLong(expiryArguments.getLast());

            return redisCacheService.add(keyValue.getFirst(), keyValue.getLast(), System.currentTimeMillis() + expiryTime);
        } catch (NumberFormatException e) {
            System.err.println("Invalid format of expiry time");
            return false;
        }
    }
}
