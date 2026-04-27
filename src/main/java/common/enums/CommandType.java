package common.enums;

public enum CommandType {
    // Auth
    LOGIN, REGISTER, REGISTER_WITH_ROLE, LOGOUT,
    // Issues
    CREATE_ISSUE, UPDATE_ISSUE, DELETE_ISSUE, GET_ISSUE, GET_ALL_ISSUES,
    ASSIGN_ISSUE, CHANGE_STATUS, SEARCH_ISSUES,
    // Comments
    ADD_COMMENT, GET_COMMENTS,
    // History
    GET_HISTORY,
    // Users
    GET_USERS, GET_USER,
    // System
    SUCCESS, ERROR, PING
}