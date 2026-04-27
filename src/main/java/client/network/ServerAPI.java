package client.network;

import common.dto.*;
import common.enums.*;
import java.io.IOException;
import java.util.List;

/**
 * High-level API for the client — hides raw network protocol.
 * Controller classes use this instead of raw NetworkCommand.
 */
public class ServerAPI {

    private final ServerConnection connection;
    private String sessionToken;
    private UserDTO currentUser;

    public ServerAPI(String host, int port) {
        this.connection = new ServerConnection(host, port);
    }

    public void connect() throws IOException {
        connection.connect();
    }

    public void disconnect() {
        connection.disconnect();
    }

    // --- Auth ---
    public UserDTO login(String username, String password) throws Exception {
        NetworkCommand cmd = new NetworkCommand(CommandType.LOGIN)
                .param("username", username)
                .param("password", password);
        NetworkCommand resp = connection.send(cmd);
        checkResponse(resp);
        sessionToken = resp.getStringParam("token");
        currentUser = (UserDTO) resp.getParam("user");
        return currentUser;
    }

    /** Public registration — always creates USER role */
    public void register(String username, String password, String email, String fullName) throws Exception {
        NetworkCommand cmd = new NetworkCommand(CommandType.REGISTER)
                .param("username", username)
                .param("password", password)
                .param("email", email)
                .param("fullName", fullName);
        checkResponse(connection.send(cmd));
    }

    /** Admin-only: create account with specific role */
    public void registerWithRole(String username, String password, String email,
                                  String fullName, Role role) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.REGISTER_WITH_ROLE))
                .param("username", username)
                .param("password", password)
                .param("email", email)
                .param("fullName", fullName)
                .param("role", role.name());
        checkResponse(connection.send(cmd));
    }

    public void logout() throws Exception {
        if (sessionToken == null) return;
        NetworkCommand cmd = new NetworkCommand(CommandType.LOGOUT);
        cmd.setSessionToken(sessionToken);
        connection.send(cmd);
        sessionToken = null;
        currentUser = null;
    }

    // --- Issues ---
    public IssueDTO createIssue(String title, String description, Priority priority, String project) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.CREATE_ISSUE))
                .param("title", title)
                .param("description", description)
                .param("priority", priority.name())
                .param("project", project);
        NetworkCommand resp = connection.send(cmd);
        checkResponse(resp);
        return (IssueDTO) resp.getParam("issue");
    }

    public IssueDTO updateIssue(int id, String title, String description, Priority priority) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.UPDATE_ISSUE))
                .param("id", String.valueOf(id))
                .param("title", title)
                .param("description", description)
                .param("priority", priority != null ? priority.name() : null);
        NetworkCommand resp = connection.send(cmd);
        checkResponse(resp);
        return (IssueDTO) resp.getParam("issue");
    }

    public void deleteIssue(int id) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.DELETE_ISSUE))
                .param("id", String.valueOf(id));
        checkResponse(connection.send(cmd));
    }

    @SuppressWarnings("unchecked")
    public List<IssueDTO> getAllIssues() throws Exception {
        NetworkCommand resp = connection.send(auth(new NetworkCommand(CommandType.GET_ALL_ISSUES)));
        checkResponse(resp);
        return (List<IssueDTO>) resp.getParam("issues");
    }

    public void assignIssue(int id, String assigneeUsername) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.ASSIGN_ISSUE))
                .param("id", String.valueOf(id))
                .param("assignee", assigneeUsername);
        checkResponse(connection.send(cmd));
    }

    public void changeStatus(int id, IssueStatus status) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.CHANGE_STATUS))
                .param("id", String.valueOf(id))
                .param("status", status.name());
        checkResponse(connection.send(cmd));
    }

    @SuppressWarnings("unchecked")
    public List<IssueDTO> searchIssues(String keyword, IssueStatus status,
                                        Priority priority, String assignee, String project) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.SEARCH_ISSUES))
                .param("keyword", keyword)
                .param("status", status != null ? status.name() : "ALL")
                .param("priority", priority != null ? priority.name() : "ALL")
                .param("assignee", assignee)
                .param("project", project);
        NetworkCommand resp = connection.send(cmd);
        checkResponse(resp);
        return (List<IssueDTO>) resp.getParam("issues");
    }

    // --- Comments ---
    public CommentDTO addComment(int issueId, String text) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.ADD_COMMENT))
                .param("issueId", String.valueOf(issueId))
                .param("text", text);
        NetworkCommand resp = connection.send(cmd);
        checkResponse(resp);
        return (CommentDTO) resp.getParam("comment");
    }

    @SuppressWarnings("unchecked")
    public List<CommentDTO> getComments(int issueId) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.GET_COMMENTS))
                .param("issueId", String.valueOf(issueId));
        NetworkCommand resp = connection.send(cmd);
        checkResponse(resp);
        return (List<CommentDTO>) resp.getParam("comments");
    }

    // --- History ---
    @SuppressWarnings("unchecked")
    public List<HistoryEntryDTO> getHistory(int issueId) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.GET_HISTORY))
                .param("issueId", String.valueOf(issueId));
        NetworkCommand resp = connection.send(cmd);
        checkResponse(resp);
        return (List<HistoryEntryDTO>) resp.getParam("history");
    }

    // --- Users ---
    @SuppressWarnings("unchecked")
    public List<UserDTO> getUsers() throws Exception {
        NetworkCommand resp = connection.send(auth(new NetworkCommand(CommandType.GET_USERS)));
        checkResponse(resp);
        return (List<UserDTO>) resp.getParam("users");
    }

    // --- Helpers ---
    private NetworkCommand auth(NetworkCommand cmd) {
        cmd.setSessionToken(sessionToken);
        return cmd;
    }

    private void checkResponse(NetworkCommand resp) throws Exception {
        if (!resp.isSuccess()) throw new Exception(resp.getMessage());
    }

    public UserDTO getCurrentUser() { return currentUser; }
    public boolean isConnected() { return connection.isConnected(); }

    public void changeUserRole(String username, Role role) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.CHANGE_USER_ROLE))
                .param("username", username)
                .param("role", role.name());
        checkResponse(connection.send(cmd));
    }

    public void deleteUser(String username) throws Exception {
        NetworkCommand cmd = auth(new NetworkCommand(CommandType.DELETE_USER))
                .param("username", username);
        checkResponse(connection.send(cmd));
    }

}