package com.samvel.restassured.tests;

import com.samvel.restassured.base.BaseApiTest;
import com.samvel.restassured.models.Todo;
import com.samvel.restassured.utils.TestDataLoader;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static io.qameta.allure.SeverityLevel.CRITICAL;
import static io.qameta.allure.SeverityLevel.NORMAL;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;

@Epic("JSONPlaceholder API")
@Feature("Todos")
public class TodosTests extends BaseApiTest {

    @DataProvider(name = "todoQueryParams")
    public Object[][] todoQueryParams() {
        List<Map<String, Object>> cases = TestDataLoader.load(
                "testdata/valid-todo-query-params.json",
                new com.fasterxml.jackson.core.type.TypeReference<List<Map<String, Object>>>() {
                });

        return cases.stream()
                .map(c -> new Object[]{
                        ((Number) c.get("userId")).intValue(),
                        (Boolean) c.get("completed")
                })
                .toArray(Object[][]::new);
    }

    @Test(description = "GET /todos returns the full collection of 200 seeded todos")
    @Story("Retrieve all todos")
    @Severity(NORMAL)
    public void getAllTodos_returnsFullCollection() {
        todosClient
                .getTodos()
                .then()
                .statusCode(200)
                .contentType("application/json")
                .body("size()", equalTo(200));
    }

    @Test(description = "GET /todos/{id} returns a todo with the expected structure")
    @Story("Retrieve todo by ID")
    @Severity(NORMAL)
    public void getTodoById_validId_returnsExpectedStructure() {
        Response response = todosClient
                .getTodoById(1);
        response
                .then()
                .statusCode(200);
        Todo todo = response.as(Todo.class);
        assertEquals(todo.getId(), Integer.valueOf(1));
        assertNotNull(todo.getUserId(), "userId must be present");
        assertNotNull(todo.getTitle(), "title must be present");
        assertNotNull(todo.getCompleted(), "completed flag must be present");
    }

    @Test(description = "GET /todos?userId=&completed= filters correctly for multiple valid combinations",
            dataProvider = "todoQueryParams")
    @Story("Filter todos by user and completion status")
    @Severity(CRITICAL)
    @Description("Data-driven: exercises several userId/completed combinations to confirm the filter "
            + "is applied on both fields simultaneously, not just one.")
    public void getTodosByUserIdAndCompleted_filtersOnBothFields(int userId, boolean completed) {
        Response response = todosClient
                .getTodosByUserIdAndCompleted(userId, completed);
        response.then()
                .statusCode(200)
                .body("userId", everyItem(equalTo(userId)))
                .body("completed", everyItem(equalTo(completed)));
    }

    @Test(description = "GET /todos?userId= returns only todos belonging to that user")
    @Story("Filter todos by user")
    @Severity(NORMAL)
    public void getTodosByUserId_returnsOnlyThatUsersTodos() {
        int userId = 1;
        todosClient
                .getTodosByUserId(userId)
                .then()
                .statusCode(200)
                .body("size()", greaterThan(0))
                .body("userId", everyItem(equalTo(userId)));
    }
}