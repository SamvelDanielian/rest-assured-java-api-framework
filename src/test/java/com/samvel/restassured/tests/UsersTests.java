package com.samvel.restassured.tests;

import com.samvel.restassured.base.BaseApiTest;
import com.samvel.restassured.models.User;
import com.samvel.restassured.utils.TestDataLoader;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.Step;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;

import static io.qameta.allure.SeverityLevel.*;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.not;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;

@Epic("JSONPlaceholder API")
@Feature("Users")
public class UsersTests extends BaseApiTest {

    @DataProvider(name = "validUserIds")
    public Object[][] validUserIds() {
        Integer[] ids = TestDataLoader.load("testdata/valid-user-ids.json", Integer[].class);
        return java.util.Arrays.stream(ids)
                .map(id -> new Object[]{id})
                .toArray(Object[][]::new);
    }

    @Test(description = "GET /users returns the full, non-empty collection with expected structure")
    @Story("Retrieve all users")
    @Severity(CRITICAL)
    @Description("Verifies the users collection endpoint returns 200, a non-empty JSON array, "
            + "and that each element carries the fields a consumer would rely on.")
    public void getAllUsers_returnsNonEmptyCollection() {
        Response response = usersClient
                .getUsers();
        response.then()
                .statusCode(200)
                .contentType("application/json")
                .body("size()", greaterThan(0))
                .body("id", not(empty()))
                .body("[0].email", not(emptyOrNullString()));
        List<User> users = response
                .jsonPath()
                .getList(".", User.class);
        assertEquals(users.size(), 10, "JSONPlaceholder is documented to seed exactly 10 users");
    }

    @Test(description = "GET /users/{id} returns the matching user with valid nested data",
            dataProvider = "validUserIds")
    @Story("Retrieve user by ID")
    @Severity(CRITICAL)
    public void getUserById_validId_returnsMatchingUser(int userId) {
        Response response = getUserByIdStep(userId);
        response.then()
                .statusCode(200)
                .body("id", equalTo(userId));
        User user = response.as(User.class);
        assertEquals(user.getId(), Integer.valueOf(userId));
        assertNotNull(user.getEmail(), "email must be present");
        assertNotNull(user.getUsername(), "username must be present");
        assertNotNull(user.getAddress(), "address must be present");
        assertNotNull(user.getAddress().getGeo(), "nested address.geo must be present");
        assertNotNull(user.getCompany(), "company must be present");
    }

    @Test(description = "GET /users/{id} with a non-existent ID returns 404")
    @Story("Retrieve user by ID")
    @Severity(NORMAL)
    @Description("Negative case: verified against the live API that an out-of-range numeric ID returns 404, not an empty 200.")
    public void getUserById_nonExistingId_returns404() {
        getUserByIdStep(999999)
                .then()
                .statusCode(404);
    }

    @Test(description = "GET /users/{id} with a non-numeric ID returns 404")
    @Story("Retrieve user by ID")
    @Severity(MINOR)
    @Description("Negative case: verified against the live API - a malformed path parameter still resolves to 404 rather than 400 or 500.")
    public void getUserById_nonNumericId_returns404() {
        usersClient
                .getUserByRawId("abc")
                .then()
                .statusCode(404);
    }

    @Test(description = "GET /users?username= filters to the matching user")
    @Story("Filter users by username")
    @Severity(NORMAL)
    @Description("Exercises query-parameter filtering, which JSONPlaceholder supports on top of path-based lookups.")
    public void getUserByUsername_returnsSingleMatchingUser() {
        Response response = usersClient
                .getUserByUsername("Bret");
        response.then()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].username", equalTo("Bret"))
                .body("[0].id", equalTo(1));
    }

    @Test(description = "GET /users?username= with an unknown username returns an empty array, not an error")
    @Story("Filter users by username")
    @Severity(MINOR)
    @Description("Known JSONPlaceholder behavior: query-parameter filters that match nothing return 200 with [] rather than 404.")
    public void getUserByUsername_unknownUsername_returnsEmptyArray() {
        Response response = usersClient
                .getUserByUsername("definitely-not-a-real-username");
        response.then()
                .statusCode(200)
                .body("size()", equalTo(0));
    }

    @Test(description = "POST /users creates a user and echoes back the submitted data with a generated ID")
    @Story("Create user")
    @Severity(NORMAL)
    @Description("Covers UsersClient.createUser(), the CRUD-write counterpart to the read-focused tests above. "
            + "Deeper write-path semantics (PUT vs PATCH, negative IDs) are exercised once, thoroughly, in "
            + "PostsTests rather than duplicated per resource - see README section 10.")
    public void createUser_returnsCreatedUserWithGeneratedId() {
        User newUser = new User();
        newUser.setName("Portfolio Test User");
        newUser.setUsername("portfolio-test-user");
        newUser.setEmail("portfolio.test.user@example.com");
        Response response = usersClient
                .createUser(newUser);
        response
                .then()
                .statusCode(201);
        User created = response.as(User.class);
        assertNotNull(created.getId(), "server must generate an id");
        assertEquals(created.getName(), newUser.getName());
        assertEquals(created.getUsername(), newUser.getUsername());
        assertEquals(created.getEmail(), newUser.getEmail());
    }

    @Step("GET /users/{id}")
    private Response getUserByIdStep(int id) {
        return usersClient
                .getUserById(id);
    }
}