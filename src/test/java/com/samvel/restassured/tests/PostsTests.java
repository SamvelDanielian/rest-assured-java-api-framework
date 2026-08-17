package com.samvel.restassured.tests;

import com.samvel.restassured.base.BaseApiTest;
import com.samvel.restassured.models.Post;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.Step;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.qameta.allure.SeverityLevel.*;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;

@Epic("JSONPlaceholder API")
@Feature("Posts")
public class PostsTests extends BaseApiTest {

    @Test(description = "GET /posts returns the full collection of 100 seeded posts")
    @Story("Retrieve all posts")
    @Severity(CRITICAL)
    public void getAllPosts_returnsFullCollection() {
        postsClient
                .getPosts()
                .then()
                .statusCode(200)
                .contentType("application/json")
                .body("size()", equalTo(100));
    }

    @Test(description = "GET /posts/{id} returns the matching post")
    @Story("Retrieve post by ID")
    @Severity(CRITICAL)
    public void getPostById_validId_returnsMatchingPost() {
        postsClient
                .getPostById(1)
                .then()
                .statusCode(200);
        Post post = postsClient
                .getPostById(1).as(Post.class);
        assertEquals(post.getId(), Integer.valueOf(1));
        assertNotNull(post.getUserId(), "userId must be present");
        assertNotNull(post.getTitle(), "title must be present");
        assertNotNull(post.getBody(), "body must be present");
    }

    @Test(description = "GET /posts/{id} with a non-existent ID returns 404")
    @Story("Retrieve post by ID")
    @Severity(NORMAL)
    public void getPostById_nonExistingId_returns404() {
        postsClient
                .getPostById(999999)
                .then()
                .statusCode(404);
    }

    @Test(description = "GET /posts?userId= returns only posts belonging to that user")
    @Story("Retrieve posts by user")
    @Severity(CRITICAL)
    @Description("Validates the userId relationship: every post returned for a given user must carry that same userId.")
    public void getPostsByUserId_returnsOnlyThatUsersPosts() {
        int userId = 1;
        postsClient
                .getPostsByUserId(userId)
                .then()
                .statusCode(200)
                .body("size()", greaterThan(0))
                .body("userId", everyItem(equalTo(userId)));
    }

    @Test(description = "GET /posts?userId= for a non-existent user returns an empty array, not an error")
    @Story("Retrieve posts by user")
    @Severity(MINOR)
    @Description("Known JSONPlaceholder behavior: filtering by a userId that doesn't exist returns 200 with [], not 404.")
    public void getPostsByUserId_nonExistingUser_returnsEmptyArray() {
        postsClient
                .getPostsByUserId(999999)
                .then()
                .statusCode(200)
                .body("size()", equalTo(0));
    }

    @Test(description = "POST /posts creates a post and echoes back the submitted data with a generated ID")
    @Story("Create post")
    @Severity(CRITICAL)
    @Description("Demonstrates the full serialize -> send -> deserialize -> assert flow: a Post POJO is "
            + "serialized to JSON, sent as the request body, and the JSON response is deserialized back "
            + "into a Post to assert on. JSONPlaceholder fakes persistence: it returns id 101 for every "
            + "successful POST but the resource is not actually stored server-side.")
    public void createPost_returnsCreatedPostWithGeneratedId() {
        Post newPost = new Post(1, "Portfolio framework test post", "Body created by REST Assured framework test.");
        Response response = createPostStep(newPost);
        response
                .then()
                .statusCode(201);
        Post created = response.as(Post.class);
        assertNotNull(created.getId(), "server must generate an id");
        assertEquals(created.getUserId(), newPost.getUserId());
        assertEquals(created.getTitle(), newPost.getTitle());
        assertEquals(created.getBody(), newPost.getBody());
    }

    @Test(description = "PUT /posts/{id} replaces the post and returns the full updated representation")
    @Story("Update post")
    @Severity(CRITICAL)
    public void updatePost_withPut_returnsFullyReplacedPost() {
        Post replacement = new Post(2, "Replaced title", "Replaced body");
        replacement.setId(1);
        Response response = postsClient
                .updatePost(1, replacement);
        response
                .then()
                .statusCode(200);
        Post updated = response.as(Post.class);
        assertEquals(updated.getId(), Integer.valueOf(1));
        assertEquals(updated.getUserId(), replacement.getUserId());
        assertEquals(updated.getTitle(), replacement.getTitle());
        assertEquals(updated.getBody(), replacement.getBody());
    }

    @Test(description = "PATCH /posts/{id} updates only the submitted fields")
    @Story("Update post")
    @Severity(CRITICAL)
    @Description("Verifies PATCH semantics differ from PUT: only the title field is sent, and the response "
            + "reflects the changed title while leaving other fields (userId, body) untouched.")
    public void patchPost_updatesOnlySpecifiedField() {
        Post partial = new Post();
        partial
                .setTitle("Patched title only");
        Response response = postsClient
                .patchPost(1, partial);
        response
                .then()
                .statusCode(200);
        Post patched = response.as(Post.class);
        assertEquals(patched.getId(), Integer.valueOf(1));
        assertEquals(patched.getTitle(), "Patched title only");
        assertNotNull(patched.getBody(), "body should be untouched by a title-only PATCH");
        assertNotNull(patched.getUserId(), "userId should be untouched by a title-only PATCH");
    }

    @Test(description = "DELETE /posts/{id} succeeds for an existing post")
    @Story("Delete post")
    @Severity(CRITICAL)
    public void deletePost_existingId_returns200() {
        postsClient
                .deletePost(1)
                .then()
                .statusCode(200);
    }

    @Test(description = "DELETE /posts/{id} on a non-existent post also returns 200 (documented API quirk)")
    @Story("Delete post")
    @Severity(MINOR)
    @Description("JSONPlaceholder does not persist state, so it cannot distinguish an existing resource from "
            + "a missing one on DELETE - it fakes success for any ID. Verified directly against the live API "
            + "rather than assumed; documented in the README as a known limitation of this mock API.")
    public void deletePost_nonExistingId_alsoReturns200() {
        postsClient
                .deletePost(999999)
                .then().statusCode(200);
    }

    @Test(description = "PUT /posts/{id} on a non-existent post returns 500 (documented API quirk)")
    @Story("Update post")
    @Severity(MINOR)
    @Description("JSONPlaceholder's underlying json-server throws when asked to fully replace a resource that "
            + "was never seeded, surfacing as an unhandled 500 rather than 404. Verified directly against the "
            + "live API (reproducible) and documented in the README as a known limitation, not assumed behavior.")
    public void updatePost_nonExistingId_returns500() {
        Post replacement = new Post(1, "does not matter", "does not matter");
        postsClient
                .updatePost(999999, replacement)
                .then()
                .statusCode(500);
    }

    @Test(description = "GET /posts/{id}/comments returns comments that all reference the parent post")
    @Story("Post/comment relationship")
    @Severity(NORMAL)
    @Description("Validates the nested-route relationship between a post and its comments.")
    public void getCommentsForPost_allBelongToParentPost() {
        int postId = 1;
        Response response = postsClient
                .getCommentsForPost(postId);
        response.then()
                .statusCode(200)
                .body("size()", greaterThan(0))
                .body("postId", everyItem(equalTo(postId)));
    }

    @Step("POST /posts")
    private Response createPostStep(Post post) {
        return postsClient.createPost(post);
    }
}