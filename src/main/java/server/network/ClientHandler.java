package server.network;

import common.dto.*;
import common.enums.*;
import server.model.*;
import server.service.AuthService;
import server.service.CommentService;
import server.service.IssueService;
import server.service.ServiceException;
import server.util.AppLogger;

import java.io.*;
import java.net.Socket;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Handles all communication with a single connected client.
 * Runs in its own thread — each client = one ClientHandler thread.
 * Demonstrates: Runnable, ObjectStreams, command dispatch pattern.
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ServiceRegistry services;
    private final int clientId;
    private ObjectInputStream in;
    private ObjectOutputStream out;

    public ClientHandler(Socket socket, ServiceRegistry services, int clientId) {
        this.socket = socket;
        this.services = services;
        this.clientId = clientId;
    }

    @Override
    public void run() {
        try {
            // ObjectOutputStream MUST be created before ObjectInputStream (flush header first)
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());

            AppLogger.info("Client #" + clientId + " handler started");

            while (!socket.isClosed()) {
                NetworkCommand cmd = (NetworkCommand) in.readObject();
                AppLogger.debug("Client #" + clientId + " sent: " + cmd.getType());
                NetworkCommand response = dispatch(cmd);
                out.writeObject(response);
                out.flush();
                out.reset(); // Prevent object caching issues
            }
        } catch (EOFException | java.net.SocketException e) {
            AppLogger.info("Client #" + clientId + " disconnected");
        } catch (Exception e) {
            AppLogger.error("Client #" + clientId + " error: " + e.getMessage());
        } finally {
            closeQuietly();
        }
    }

    private NetworkCommand dispatch(NetworkCommand cmd) {
        try {
            switch (cmd.getType()) {
                case LOGIN:         return handleLogin(cmd);
                case REGISTER:      return handleRegister(cmd);
                case LOGOUT:        return handleLogout(cmd);
                case CREATE_ISSUE:  return handleCreateIssue(cmd);
                case REGISTER_WITH_ROLE: return handleRegisterWithRole(cmd);
                case UPDATE_ISSUE:  return handleUpdateIssue(cmd);
                case DELETE_ISSUE:  return handleDeleteIssue(cmd);
                case GET_ISSUE:     return handleGetIssue(cmd);
                case GET_ALL_ISSUES:return handleGetAllIssues(cmd);
                case ASSIGN_ISSUE:  return handleAssignIssue(cmd);
                case CHANGE_STATUS: return handleChangeStatus(cmd);
                case SEARCH_ISSUES: return handleSearchIssues(cmd);
                case ADD_COMMENT:   return handleAddComment(cmd);
                case GET_COMMENTS:  return handleGetComments(cmd);
                case GET_HISTORY:   return handleGetHistory(cmd);
                case GET_USERS:     return handleGetUsers(cmd);
                case CHANGE_USER_ROLE: return handleChangeUserRole(cmd);
                case DELETE_USER:      return handleDeleteUser(cmd);
                case PING:          return NetworkCommand.success("pong");
                default:            return NetworkCommand.error("Unknown command: " + cmd.getType());
            }
        } catch (ServiceException e) {
            return NetworkCommand.error(e.getMessage());
        } catch (Exception e) {
            AppLogger.error("Dispatch error: " + e.getMessage());
            return NetworkCommand.error("Server error: " + e.getMessage());
        }
    }

    // --- Auth handlers ---
    private NetworkCommand handleLogin(NetworkCommand cmd) throws ServiceException {
        String username = cmd.getStringParam("username");
        String password = cmd.getStringParam("password");
        Session session = services.getAuthService().login(username, password);
        NetworkCommand resp = NetworkCommand.success("Login successful");
        resp.param("token", session.getToken());
        resp.param("user", session.getUser().toDTO());
        return resp;
    }

    private NetworkCommand handleRegister(NetworkCommand cmd) throws ServiceException {
        String username = cmd.getStringParam("username");
        String password = cmd.getStringParam("password");
        String email    = cmd.getStringParam("email");
        String fullName = cmd.getStringParam("fullName");
        // Public registration always creates USER — role param is ignored
        services.getAuthService().register(username, password, email, fullName, Role.USER);
        return NetworkCommand.success("Registration successful. You can now log in.");
    }

    private NetworkCommand handleRegisterWithRole(NetworkCommand cmd) throws ServiceException {
        User actor = auth(cmd);
        if (!actor.canManageUsers()) throw new ServiceException("Only Admins can create privileged accounts");
        String username = cmd.getStringParam("username");
        String password = cmd.getStringParam("password");
        String email    = cmd.getStringParam("email");
        String fullName = cmd.getStringParam("fullName");
        Role role = Role.valueOf(cmd.getStringParam("role"));
        ((server.service.impl.AuthServiceImpl) services.getAuthService())
                .registerWithRole(username, password, email, fullName, role, actor);
        return NetworkCommand.success("Account created with role " + role);
    }

    private NetworkCommand handleLogout(NetworkCommand cmd) {
        services.getAuthService().logout(cmd.getSessionToken());
        return NetworkCommand.success("Logged out");
    }

    // --- Issue handlers ---
    private NetworkCommand handleCreateIssue(NetworkCommand cmd) throws ServiceException {
        User actor = auth(cmd);
        String title       = cmd.getStringParam("title");
        String description = cmd.getStringParam("description");
        Priority priority  = Priority.valueOf(cmd.getStringParam("priority"));
        String project     = cmd.getStringParam("project");

        Issue issue = services.getIssueService().createIssue(title, description, priority, project, actor);
        NetworkCommand resp = NetworkCommand.success("Issue created");
        resp.param("issue", issue.toDTO());
        return resp;
    }

    private NetworkCommand handleUpdateIssue(NetworkCommand cmd) throws ServiceException {
        User actor = auth(cmd);
        int id = Integer.parseInt(cmd.getStringParam("id"));
        String title       = cmd.getStringParam("title");
        String description = cmd.getStringParam("description");
        String priorityStr = cmd.getStringParam("priority");
        Priority priority  = priorityStr != null ? Priority.valueOf(priorityStr) : null;

        Issue issue = services.getIssueService().updateIssue(id, title, description, priority, actor);
        NetworkCommand resp = NetworkCommand.success("Issue updated");
        resp.param("issue", issue.toDTO());
        return resp;
    }

    private NetworkCommand handleDeleteIssue(NetworkCommand cmd) throws ServiceException {
        User actor = auth(cmd);
        int id = Integer.parseInt(cmd.getStringParam("id"));
        services.getIssueService().deleteIssue(id, actor);
        return NetworkCommand.success("Issue deleted");
    }

    private NetworkCommand handleGetIssue(NetworkCommand cmd) throws ServiceException {
        auth(cmd);
        int id = Integer.parseInt(cmd.getStringParam("id"));
        Issue issue = services.getIssueService().getIssue(id);
        NetworkCommand resp = NetworkCommand.success("OK");
        resp.param("issue", issue.toDTO());
        return resp;
    }

    private NetworkCommand handleGetAllIssues(NetworkCommand cmd) throws ServiceException {
        User actor = auth(cmd);
        List<IssueDTO> issues = ((server.service.impl.IssueServiceImpl) services.getIssueService())
                .getIssuesForUser(actor).stream()
                .map(Issue::toDTO).collect(Collectors.toList());
        NetworkCommand resp = NetworkCommand.success("OK");
        resp.param("issues", issues);
        return resp;
    }

    private NetworkCommand handleAssignIssue(NetworkCommand cmd) throws ServiceException {
        User actor = auth(cmd);
        int id = Integer.parseInt(cmd.getStringParam("id"));
        String assignee = cmd.getStringParam("assignee");
        services.getIssueService().assignIssue(id, assignee, actor);
        return NetworkCommand.success("Issue assigned");
    }

    private NetworkCommand handleChangeStatus(NetworkCommand cmd) throws ServiceException {
        User actor = auth(cmd);
        int id = Integer.parseInt(cmd.getStringParam("id"));
        IssueStatus status = IssueStatus.valueOf(cmd.getStringParam("status"));
        services.getIssueService().changeStatus(id, status, actor);
        return NetworkCommand.success("Status changed to " + status.getDisplayName());
    }

    private NetworkCommand handleSearchIssues(NetworkCommand cmd) throws ServiceException {
        auth(cmd);
        String keyword = cmd.getStringParam("keyword");
        String statusStr   = cmd.getStringParam("status");
        String priorityStr = cmd.getStringParam("priority");
        String assignee    = cmd.getStringParam("assignee");
        String project     = cmd.getStringParam("project");

        IssueStatus status = (statusStr != null && !statusStr.equals("ALL")) ? IssueStatus.valueOf(statusStr) : null;
        Priority priority  = (priorityStr != null && !priorityStr.equals("ALL")) ? Priority.valueOf(priorityStr) : null;

        List<IssueDTO> issues = services.getIssueService()
                .searchIssues(keyword, status, priority, assignee, project)
                .stream().map(Issue::toDTO).collect(Collectors.toList());
        NetworkCommand resp = NetworkCommand.success("OK");
        resp.param("issues", issues);
        return resp;
    }

    // --- Comment handlers ---
    private NetworkCommand handleAddComment(NetworkCommand cmd) throws ServiceException {
        User actor = auth(cmd);
        int issueId = Integer.parseInt(cmd.getStringParam("issueId"));
        String text = cmd.getStringParam("text");
        Comment comment = services.getCommentService().addComment(issueId, text, actor);
        NetworkCommand resp = NetworkCommand.success("Comment added");
        resp.param("comment", comment.toDTO());
        return resp;
    }

    private NetworkCommand handleGetComments(NetworkCommand cmd) throws ServiceException {
        auth(cmd);
        int issueId = Integer.parseInt(cmd.getStringParam("issueId"));
        List<CommentDTO> comments = services.getCommentService().getComments(issueId)
                .stream().map(Comment::toDTO).collect(Collectors.toList());
        NetworkCommand resp = NetworkCommand.success("OK");
        resp.param("comments", comments);
        return resp;
    }

    // --- History handler ---
    private NetworkCommand handleGetHistory(NetworkCommand cmd) throws ServiceException {
        auth(cmd);
        int issueId = Integer.parseInt(cmd.getStringParam("issueId"));
        List<HistoryEntryDTO> history = services.getHistoryRepository().findByIssueId(issueId)
                .stream().map(HistoryEntry::toDTO).collect(Collectors.toList());
        NetworkCommand resp = NetworkCommand.success("OK");
        resp.param("history", history);
        return resp;
    }

    // --- Users handler ---
    private NetworkCommand handleGetUsers(NetworkCommand cmd) throws ServiceException {
        auth(cmd);
        List<UserDTO> users = services.getUserRepository().findAll()
                .stream().map(User::toDTO).collect(Collectors.toList());
        NetworkCommand resp = NetworkCommand.success("OK");
        resp.param("users", users);
        return resp;
    }

    // --- Auth helper ---
    private User auth(NetworkCommand cmd) throws ServiceException {
        return services.getAuthService().validateSession(cmd.getSessionToken());
    }

    private void closeQuietly() {
        try { if (!socket.isClosed()) socket.close(); } catch (IOException ignored) {}
    }

    private NetworkCommand handleChangeUserRole(NetworkCommand cmd) throws ServiceException {
        User actor = auth(cmd);
        String targetUsername = cmd.getStringParam("username");
        Role newRole = Role.valueOf(cmd.getStringParam("role"));
        ((server.service.impl.AuthServiceImpl) services.getAuthService())
                .changeUserRole(targetUsername, newRole, actor);
        return NetworkCommand.success("Role updated to " + newRole);
    }

    private NetworkCommand handleDeleteUser(NetworkCommand cmd) throws ServiceException {
        User actor = auth(cmd);
        String targetUsername = cmd.getStringParam("username");
        ((server.service.impl.AuthServiceImpl) services.getAuthService())
                .deleteUser(targetUsername, actor);
        return NetworkCommand.success("User deleted");
    }

}