package server.network;

import server.db.DatabaseManager;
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
 * Now uses JDBC + MySQL repositories instead of file serialization.
 */
public class IssueTrackerServer {

    public static final int PORT = 9090;
    private static final int THREAD_POOL_SIZE = 20;

    private final ServerSocket serverSocket;
    private final ExecutorService threadPool;
    private final ServiceRegistry serviceRegistry;
    private volatile boolean running = false;
    private final AtomicInteger clientCount = new AtomicInteger(0);

    public IssueTrackerServer() throws IOException {
        // Wire up JDBC repositories
        JdbcUserRepository    userRepo    = new JdbcUserRepository();
        JdbcIssueRepository   issueRepo   = new JdbcIssueRepository(userRepo);
        JdbcCommentRepository commentRepo = new JdbcCommentRepository(userRepo);
        JdbcHistoryRepository historyRepo = new JdbcHistoryRepository(userRepo);

        AuthService    authService    = new AuthServiceImpl(userRepo);
        IssueService   issueService   = new IssueServiceImpl(issueRepo, userRepo, historyRepo);
        CommentService commentService = new CommentServiceImpl(commentRepo, issueRepo);

        this.serviceRegistry = new ServiceRegistry(authService, issueService,
                commentService, historyRepo, userRepo);

        this.serverSocket = new ServerSocket(PORT);
        this.threadPool   = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        AppLogger.info("IssueTracker Server initialized on port " + PORT);
    }

    public void start() {
        running = true;
        AppLogger.info("Server started. Waiting for connections...");
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop, "ShutdownHook"));

        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                int id = clientCount.incrementAndGet();
                AppLogger.info("Client #" + id + " connected from " + clientSocket.getInetAddress());
                threadPool.submit(new ClientHandler(clientSocket, serviceRegistry, id));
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
        DatabaseManager.getInstance().close();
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
