package redis.service.thread;

import redis.dto.RedisInstance;
import redis.rdb.RDBService;
import redis.service.message.RedisCommandParser;
import redis.service.message.RedisRespMessageParser;
import redis.service.replica.ReplicaSyncService;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.HexFormat;
import java.util.List;

import static redis.util.InputStreamUtil.getInputStreamBytes;

public class RedisCliThread implements Runnable {

    private Thread thread;
    private final Socket clientSocket;
    private final String threadName;
    private final RedisCommandParser commandParser;
    private final RedisRespMessageParser respParser;
    private final ReplicaSyncService replicaSyncService;

    public RedisCliThread(Socket clientSocket, String threadName, ReplicaSyncService replicaSyncService) {
        this.clientSocket = clientSocket;
        this.threadName = threadName;
        this.commandParser = new RedisCommandParser();
        this.respParser = new RedisRespMessageParser();
        this.replicaSyncService = replicaSyncService;

        System.out.println("Creating " + threadName);
    }

    @Override
    public void run() {
        System.out.println("Running " + this.threadName);

        // Wait for connection from client.
        try (InputStream inputStream = clientSocket.getInputStream();
             OutputStream outputStream = clientSocket.getOutputStream()) {

            while (!clientSocket.isClosed()) {
                byte[] clientInput = getInputStreamBytes(inputStream);

                if (clientInput.length == 0) {
                    break;
                }

                List<String> parsedParts = respParser.parse(clientInput);
                byte[] result = commandParser.parse(parsedParts);

                if (result != null) {
                    outputStream.write(result);
                    outputStream.flush();

                    if (parsedParts.getFirst().equalsIgnoreCase("PSYNC")) {
                        byte[] rdbFileContent = HexFormat.of().parseHex(RDBService.getRdbFileAsString());
                        String contentLength = "$" + rdbFileContent.length + "\r\n";

                        outputStream.write(contentLength.getBytes());
                        outputStream.flush();

                        outputStream.write(rdbFileContent);
                        outputStream.flush();
                        if (shouldPropagate()) {
                            System.out.println("Propagating data to replica instances");
    //                        outputStream.write(String.join(" ", parsedParts).getBytes());
                            outputStream.write(String.join("dolbaeb tq nahoi").getBytes());
                            outputStream.flush();
                        }
                    }

                }
            }
        } catch (IOException e) {
            System.err.println("IOException while reading input from client: " + e.getMessage());
        } finally {
            closeClientSocket(clientSocket);
        }
    }

    public void start() {
        System.out.println("Starting " + this.threadName);

        if (thread == null) {
            thread = new Thread(this);
            thread.start();
        }
    }

    private static void closeClientSocket(Socket clientSocket) {
        try {
            clientSocket.close();
        } catch (IOException e) {
            System.err.println("IOException while closing client socket: " + e.getMessage());
        }
    }

    private static boolean shouldPropagate() {
        RedisInstance instance = RedisInstance.getInstance();

        return instance.isMaster() && !instance.getReplicaPorts().isEmpty();
    }
}
