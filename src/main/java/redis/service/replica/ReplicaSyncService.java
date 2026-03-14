package redis.service.replica;

import redis.util.MessageToRespUtil;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;

public class ReplicaSyncService {

    private final String host;
    private final int port;

    public ReplicaSyncService(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public void handleHandshake(int slavePort) {
        String line;

        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()))) {

            out.write(MessageToRespUtil.toArray("PING"));
            out.flush();

            boolean replfConfCompleted = false;
            while ((line = in.readLine()) != null) {
                String request;

                switch (line.toLowerCase()) {
                    case "+pong":
                        request = "REPLCONF listening-port " + slavePort;
                        System.out.println("Sending " + request);
                        out.write(MessageToRespUtil.toArray(request));
                        out.flush();
                        break;
                    case "+ok":
                        request ="REPLCONF capa eof capa psync2";
                        System.out.println("Sending " + request);
                        out.write(MessageToRespUtil.toArray(request));
                        out.flush();

                        request = "PSYNC ? -1";
                        System.out.println("Sending " + request);
                        out.write(MessageToRespUtil.toArray(request));
                        out.flush();

                        System.out.println("Sync completed");
                        break;
                    default:
                        System.out.println("Unhandled response: " + line);
                        break;
                }

//                if (replfConfCompleted) {
//                    request = "PSYNC ? -1";
//                    System.out.println("Sending " + request);
//                    out.write(MessageToRespUtil.toArray(request));
//                    out.flush();
//
//                    System.out.println("Sync completed");
//                }
            }
        } catch (IOException e) {
            System.out.println("Exception: " + e.getMessage());
        }
    }
}
