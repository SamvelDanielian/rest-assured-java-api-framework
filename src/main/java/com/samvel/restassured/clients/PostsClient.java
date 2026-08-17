package com.samvel.restassured.clients;

import com.samvel.restassured.models.Post;
import io.restassured.response.Response;

import java.util.Map;

public class PostsClient extends BaseApiClient {

    private static final String POSTS = "/posts";
    private static final String POST_BY_ID = "/posts/{id}";
    private static final String COMMENTS_FOR_POST = "/posts/{id}/comments";

    public Response getPosts() {
        return get(POSTS);
    }

    public Response getPostById(int id) {
        return get(POST_BY_ID, id);
    }

    public Response getPostsByUserId(int userId) {
        return get(POSTS, Map.of("userId", userId));
    }

    public Response getCommentsForPost(int postId) {
        return get(COMMENTS_FOR_POST, postId);
    }

    public Response createPost(Post post) {
        return post(POSTS, post);
    }

    public Response updatePost(int id, Post post) {
        return put(POST_BY_ID, post, id);
    }

    public Response patchPost(int id, Post partialPost) {
        return patch(POST_BY_ID, partialPost, id);
    }

    public Response deletePost(int id) {
        return delete(POST_BY_ID, id);
    }
}