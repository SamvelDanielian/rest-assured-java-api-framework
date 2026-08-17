package com.samvel.restassured.clients;

import com.samvel.restassured.models.User;
import io.restassured.response.Response;

import java.util.Map;

public class UsersClient extends BaseApiClient {

    private static final String USERS = "/users";
    private static final String USER_BY_ID = "/users/{id}";

    public Response getUsers() {
        return get(USERS);
    }

    public Response getUserById(int id) {
        return get(USER_BY_ID, id);
    }

    public Response getUserByRawId(String rawId) {
        return get(USER_BY_ID, rawId);
    }

    public Response getUserByUsername(String username) {
        return get(USERS, Map.of("username", username));
    }

    public Response createUser(User user) {
        return post(USERS, user);
    }

    public Response updateUser(int id, User user) {
        return put(USER_BY_ID, user, id);
    }

    public Response deleteUser(int id) {
        return delete(USER_BY_ID, id);
    }
}