package redis;

import redis.dto.RedisInstance;
import redis.service.replica.ReplicaSyncService;
import redis.service.thread.RedisCliThread;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static redis.util.RandomStringGeneratorUtil.generateRandomString;

public class RedisApplication {

    private int SERVER_PORT = 6379;
    private ReplicaSyncService replicaSyncService;

    private final ExecutorService executorService = Executors.newFixedThreadPool(2);
    private final AtomicInteger threadCounter = new AtomicInteger(0);
    private final Map<String, Consumer<String>> flagAndItsMethod = Map.of(
            "--port", this::handleApplicationPort,
            "--replicaof", this::handleReplicaArgument
    );

    public void run(String[] args) {
        Map<String, String> flagsToValues = mapFlagsToValues(args);

        if (flagsToValues.isEmpty()) {
            initInstanceInfo("master", generateRandomString());
            System.out.println("Booting up master");

            executorService.submit(() -> runApplicationOnPort(SERVER_PORT));
        } else {
            flagsToValues.forEach((flag, value) -> executorService.submit(() -> flagAndItsMethod.get(flag).accept(value)));
        }

        executorService.shutdown();
    }

    private void runApplicationOnPort(Integer applicationPort) {
        try (ServerSocket serverSocket = new ServerSocket(applicationPort)) {
            System.out.println("Server listening on port: " + applicationPort);

            serverSocket.setReuseAddress(true);

            while (true) {
                // Wait for connection from client.
                Socket clientSocket = serverSocket.accept();
                String threadName = "Redis CLI client thread: " + threadCounter.incrementAndGet();

                new RedisCliThread(clientSocket, threadName, replicaSyncService).start();
            }

        } catch (IOException e) {
            System.out.println("IOException while running server socket:  " + e.getMessage());
        }
    }

    private void handleApplicationPort(String port) {
        try {
            SERVER_PORT = Integer.parseInt(port);
            runApplicationOnPort(SERVER_PORT);
        } catch (NumberFormatException ex) {
            System.err.println(String.format("Failed to parse a custom port number: %s", port));
            System.exit(1);
        }
    }

    private SortedMap<String, String> mapFlagsToValues(String[] args) {
        SortedMap<String, String> flagsToValues = new TreeMap<>();

        for (int i = 0; i < args.length; i++) {
            if (i + 1 < args.length && args[i].startsWith("--") && !args[i + 1].startsWith("--")) {
                flagsToValues.put(args[i].toLowerCase(), args[i + 1]);
            }
        }
        return flagsToValues;
    }

    private void handleReplicaArgument(String masterAddress) {
        ReplicaSyncService syncService = initSyncService(masterAddress);

        System.out.println("Connecting to master server: " + masterAddress);
        initInstanceInfo("slave", "");

        syncService.handleHandshake(SERVER_PORT);
    }

    private void initInstanceInfo(String role, String masterReplicationId) {
        RedisInstance
                .getInstance()
                .setMasterReplicationId(masterReplicationId)
                .setRole(role);
    }

    private ReplicaSyncService initSyncService(String masterServerAddr) {
        List<String> addrParts = Arrays
                .stream(masterServerAddr.split(" "))
                .filter(Objects::nonNull)
                .toList();

        if (addrParts.isEmpty() || addrParts.size() < 2) {
            throw new IllegalStateException("No master server address provided");
        }

        String host = addrParts.getFirst();
        int port;

        try {
            port = Integer.parseInt(addrParts.getLast());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Provided port is not numerical: " + addrParts.getLast());
        }

        return new ReplicaSyncService(host, port);
    }
}
