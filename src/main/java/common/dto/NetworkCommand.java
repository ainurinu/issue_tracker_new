package common.dto;

import common.enums.CommandType;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Universal protocol message exchanged between client and server.
 * Carries command type, session token, and arbitrary payload parameters.
 */
public class NetworkCommand implements Serializable {
    private static final long serialVersionUID = 1L;

    private CommandType type;
    private String sessionToken;
    private Map<String, Object> params;
    private boolean success;
    private String message;

    public NetworkCommand() {
        this.params = new HashMap<>();
    }

    public NetworkCommand(CommandType type) {
        this.type = type;
        this.params = new HashMap<>();
    }

    // --- Builder-style helpers ---
    public NetworkCommand param(String key, Object value) {
        params.put(key, value);
        return this;
    }

    public Object getParam(String key) { return params.get(key); }

    public String getStringParam(String key) {
        Object v = params.get(key);
        return v != null ? v.toString() : null;
    }

    // --- Getters / Setters ---
    public CommandType getType() { return type; }
    public void setType(CommandType type) { this.type = type; }

    public String getSessionToken() { return sessionToken; }
    public void setSessionToken(String sessionToken) { this.sessionToken = sessionToken; }

    public Map<String, Object> getParams() { return params; }
    public void setParams(Map<String, Object> params) { this.params = params; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    // --- Factory methods ---
    public static NetworkCommand success(String message) {
        NetworkCommand cmd = new NetworkCommand(CommandType.SUCCESS);
        cmd.setSuccess(true);
        cmd.setMessage(message);
        return cmd;
    }

    public static NetworkCommand error(String message) {
        NetworkCommand cmd = new NetworkCommand(CommandType.ERROR);
        cmd.setSuccess(false);
        cmd.setMessage(message);
        return cmd;
    }

    @Override
    public String toString() {
        return "NetworkCommand{type=" + type + ", success=" + success + ", message=" + message + "}";
    }
}
