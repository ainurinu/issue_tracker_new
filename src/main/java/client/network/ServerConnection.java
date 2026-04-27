package client.network;

import common.dto.NetworkCommand;
import common.enums.CommandType;

import java.io.*;
import java.net.Socket;

/**
 * Thread-safe client-side socket wrapper.
 * Sends NetworkCommand objects and receives responses synchronously.
 */
public class ServerConnection {

    private final String host;
    private final int port;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private volatile boolean connected = false;

    public ServerConnection(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public synchronized void connect() throws IOException {
        socket = new Socket(host, port);
        socket.setSoTimeout(10000); // 10s read timeout
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());
        connected = true;
    }

    public synchronized NetworkCommand send(NetworkCommand command) throws IOException {
        if (!connected) throw new IOException("Not connected to server");
        try {
            out.writeObject(command);
            out.flush();
            out.reset();
            return (NetworkCommand) in.readObject();
        } catch (ClassNotFoundException e) {
            throw new IOException("Protocol error: " + e.getMessage());
        }
    }

    public boolean isConnected() { return connected && socket != null && !socket.isClosed(); }

    public synchronized void disconnect() {
        connected = false;
        try {
            if (out != null) {
                NetworkCommand logout = new NetworkCommand(CommandType.LOGOUT);
                out.writeObject(logout);
                out.flush();
            }
        } catch (IOException ignored) {}
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }
}
