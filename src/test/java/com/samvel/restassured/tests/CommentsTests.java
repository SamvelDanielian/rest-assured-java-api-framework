package com.samvel.restassured.tests;

import com.samvel.restassured.base.BaseApiTest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import java.util.List;

import static io.qameta.allure.SeverityLevel.*;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.testng.Assert.assertEquals;

@Epic("JSONPlaceholder API")
@Feature("Comments")
public class CommentsTests extends BaseApiTest {

    @Test(description = "GET /comments returns the full collection of 500 seeded comments")
    @Story("Retrieve all comments")
    @Severity(NORMAL)
    public void getAllComments_returnsFullCollection() {
        commentsClient
                .getComments()
                .then()
                .statusCode(200)
                .contentType("application/json")
                .body("size()", equalTo(500));
    }

    @Test(description = "GET /comments?postId= returns only comments for that post")
    @Story("Retrieve comments by post")
    @Severity(CRITICAL)
    @Description("Validates the postId relationship via query-parameter filtering.")
    public void getCommentsByPostId_returnsOnlyThatPostsComments() {
        int postId = 1;
        commentsClient
                .getCommentsByPostId(postId)
                .then()
                .statusCode(200)
                .body("size()", greaterThan(0))
                .body("postId", everyItem(equalTo(postId)));
    }

    @Test(description = "Query-param filtering and the nested route return the same relationship data")
    @Story("Retrieve comments by post")
    @Severity(NORMAL)
    @Description("JSONPlaceholder documents /comments?postId=1 and /posts/1/comments as equivalent; "
            + "this test cross-checks both routes return the same set of comment IDs.")
    public void getCommentsByPostId_matchesNestedPostCommentsRoute() {
        int postId = 1;
        Response viaQueryParam = commentsClient
                .getCommentsByPostId(postId);
        Response viaNestedRoute = postsClient
                .getCommentsForPost(postId);
        List<Integer> idsFromQueryParam = viaQueryParam
                .jsonPath()
                .getList("id", Integer.class);
        List<Integer> idsFromNestedRoute = viaNestedRoute
                .jsonPath()
                .getList("id", Integer.class);
        assertEquals(idsFromQueryParam, idsFromNestedRoute, "both routes are documented as equivalent and must return identical comment sets");
    }

    @Test(description = "GET /comments?postId= for a non-existent post returns an empty array, not an error")
    @Story("Retrieve comments by post")
    @Severity(MINOR)
    public void getCommentsByPostId_nonExistingPost_returnsEmptyArray() {
        commentsClient
                .getCommentsByPostId(999999)
                .then()
                .statusCode(200)
                .body("size()", equalTo(0));
    }
}