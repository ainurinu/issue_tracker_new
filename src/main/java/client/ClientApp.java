package client;

import client.gui.LoginFrame;
import client.network.ServerAPI;

import javax.swing.*;

/**
 * Client application entry point.
 * Sets up Look & Feel and launches the Login window.
 */
public class ClientApp {
    public static void main(String[] args) {
        // Use system L&F for native appearance
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Fall back to default
        }

        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 9090;

        ServerAPI api = new ServerAPI(host, port);

        SwingUtilities.invokeLater(() -> {
            LoginFrame login = new LoginFrame(api);
            login.setVisible(true);
        });
    }
}
