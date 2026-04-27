package server.network;

import server.repository.*;
import server.repository.impl.*;
import server.service.*;
import server.service.impl.*;
import server.util.AppLogger;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Multi-threaded TCP server.
 * Each client connection is handled in a separate thread via thread pool.
 * Demonstrates: multithreading, ExecutorService, thread-safe services.
 */
public class IssueTrackerServer {

    public static final int PORT = 9090;
    private static final String DATA_DIR = "data";
    private static final int THREAD_POOL_SIZE = 20;

    private final ServerSocket serverSocket;
    private final ExecutorService threadPool;
    private final ServiceRegistry serviceRegistry;
    private volatile boolean running = false;
    private final AtomicInteger clientCount = new AtomicInteger(0);

    public IssueTrackerServer() throws IOException {
        // Wire up the full dependency graph
        UserRepository userRepo = new FileUserRepository(DATA_DIR);
        IssueRepository issueRepo = new FileIssueRepository(DATA_DIR);
        CommentRepository commentRepo = new FileCommentRepository(DATA_DIR);
        HistoryRepository historyRepo = new FileHistoryRepository(DATA_DIR);

        AuthService authService = new AuthServiceImpl(userRepo);
        IssueService issueService = new IssueServiceImpl(issueRepo, userRepo, historyRepo);
        CommentService commentService = new CommentServiceImpl(commentRepo, issueRepo);

        this.serviceRegistry = new ServiceRegistry(authService, issueService,
                commentService, historyRepo, userRepo);

        this.serverSocket = new ServerSocket(PORT);
        this.threadPool = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        AppLogger.info("IssueTracker Server initialized on port " + PORT);
    }

    public void start() {
        running = true;
        AppLogger.info("Server started. Waiting for connections...");

        // Shutdown hook for graceful stop
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop, "ShutdownHook"));

        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                int id = clientCount.incrementAndGet();
                AppLogger.info("Client #" + id + " connected from " + clientSocket.getInetAddress());

                ClientHandler handler = new ClientHandler(clientSocket, serviceRegistry, id);
                threadPool.submit(handler);
            } catch (IOException e) {
                if (running) AppLogger.error("Accept error: " + e.getMessage());
            }
        }
    }

    public void stop() {
        running = false;
        threadPool.shutdown();
        try {
            if (!serverSocket.isClosed()) serverSocket.close();
        } catch (IOException ignored) {}
        AppLogger.info("Server stopped.");
        AppLogger.shutdown();
    }

    public static void main(String[] args) {
        try {
            IssueTrackerServer server = new IssueTrackerServer();
            server.start();
        } catch (IOException e) {
            AppLogger.error("Failed to start server: " + e.getMessage());
            System.exit(1);
        }
    }
}
