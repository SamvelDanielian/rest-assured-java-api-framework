package com.samvel.restassured.clients;

import io.restassured.response.Response;

import java.util.Map;

public class TodosClient extends BaseApiClient {

    private static final String TODOS = "/todos";
    private static final String TODO_BY_ID = "/todos/{id}";

    public Response getTodos() {
        return get(TODOS);
    }

    public Response getTodoById(int id) {
        return get(TODO_BY_ID, id);
    }

    public Response getTodosByUserId(int userId) {
        return get(TODOS, Map.of("userId", userId));
    }

    public Response getTodosByUserIdAndCompleted(int userId, boolean completed) {
        return get(TODOS, Map.of("userId", userId, "completed", completed));
    }
}