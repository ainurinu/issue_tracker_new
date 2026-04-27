package server.util;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Async file logger using a BlockingQueue and dedicated writer thread.
 * Demonstrates: multithreading, Producer-Consumer pattern, File I/O.
 */
public class AppLogger {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final BlockingQueue<String> logQueue = new LinkedBlockingQueue<>();
    private static PrintWriter fileWriter;
    private static volatile boolean running = false;
    private static Thread writerThread;

    static {
        startAsyncWriter("data/app.log");
    }

    public static void startAsyncWriter(String logPath) {
        if (running) return;
        running = true;
        try {
            new File(logPath).getParentFile().mkdirs();
            fileWriter = new PrintWriter(new FileWriter(logPath, true), true);
        } catch (IOException e) {
            System.err.println("Cannot open log file: " + e.getMessage());
        }
        writerThread = new Thread(() -> {
            while (running || !logQueue.isEmpty()) {
                try {
                    String msg = logQueue.poll(200, java.util.concurrent.TimeUnit.MILLISECONDS);
                    if (msg != null) {
                        System.out.println(msg);
                        if (fileWriter != null) fileWriter.println(msg);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            if (fileWriter != null) fileWriter.close();
        }, "LogWriter");
        writerThread.setDaemon(true);
        writerThread.start();
    }

    private static void log(String level, String message) {
        String entry = String.format("[%s] [%s] [%s] %s",
                LocalDateTime.now().format(FMT), level,
                Thread.currentThread().getName(), message);
        logQueue.offer(entry);
    }

    public static void info(String msg)  { log("INFO ", msg); }
    public static void warn(String msg)  { log("WARN ", msg); }
    public static void error(String msg) { log("ERROR", msg); }
    public static void debug(String msg) { log("DEBUG", msg); }

    public static void shutdown() {
        running = false;
        if (writerThread != null) {
            try { writerThread.join(2000); } catch (InterruptedException ignored) {}
        }
    }
}
