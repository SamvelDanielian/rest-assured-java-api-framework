package com.samvel.restassured.clients;

import io.restassured.response.Response;

import java.util.Map;

public class CommentsClient extends BaseApiClient {

    private static final String COMMENTS = "/comments";

    public Response getComments() {
        return get(COMMENTS);
    }

    public Response getCommentsByPostId(int postId) {
        return get(COMMENTS, Map.of("postId", postId));
    }
}