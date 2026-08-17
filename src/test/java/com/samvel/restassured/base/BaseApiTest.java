package com.samvel.restassured.base;

import com.samvel.restassured.clients.AlbumsClient;
import com.samvel.restassured.clients.CommentsClient;
import com.samvel.restassured.clients.PostsClient;
import com.samvel.restassured.clients.TodosClient;
import com.samvel.restassured.clients.UsersClient;
import org.testng.annotations.BeforeClass;

public abstract class BaseApiTest {

    protected UsersClient usersClient;
    protected PostsClient postsClient;
    protected CommentsClient commentsClient;
    protected AlbumsClient albumsClient;
    protected TodosClient todosClient;

    @BeforeClass(alwaysRun = true)
    public void initializeClients() {
        usersClient = new UsersClient();
        postsClient = new PostsClient();
        commentsClient = new CommentsClient();
        albumsClient = new AlbumsClient();
        todosClient = new TodosClient();
    }
}