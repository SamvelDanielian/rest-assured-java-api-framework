package com.samvel.restassured.tests;

import com.samvel.restassured.base.BaseApiTest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.Story;
import org.testng.annotations.Test;

import static io.qameta.allure.SeverityLevel.MINOR;
import static io.qameta.allure.SeverityLevel.NORMAL;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

@Epic("JSONPlaceholder API")
@Feature("Albums")
public class AlbumsTests extends BaseApiTest {

    @Test(description = "GET /albums returns the full collection of 100 seeded albums")
    @Story("Retrieve all albums")
    @Severity(NORMAL)
    public void getAllAlbums_returnsFullCollection() {
        albumsClient
                .getAlbums()
                .then()
                .statusCode(200)
                .contentType("application/json")
                .body("size()", equalTo(100));
    }

    @Test(description = "GET /albums/{id} returns the matching album")
    @Story("Retrieve album by ID")
    @Severity(NORMAL)
    public void getAlbumById_validId_returnsMatchingAlbum() {
        albumsClient
                .getAlbumById(1)
                .then()
                .statusCode(200)
                .body("id", equalTo(1))
                .body("userId", notNullValue())
                .body("title", not(emptyOrNullString()));
    }

    @Test(description = "GET /albums/{id} with a non-existent ID returns 404")
    @Story("Retrieve album by ID")
    @Severity(MINOR)
    public void getAlbumById_nonExistingId_returns404() {
        albumsClient
                .getAlbumById(99999)
                .then()
                .statusCode(404);
    }

    @Test(description = "GET /albums?userId= returns only albums belonging to that user")
    @Story("Retrieve albums by user")
    @Severity(NORMAL)
    public void getAlbumsByUserId_returnsOnlyThatUsersAlbums() {
        int userId = 1;
        albumsClient
                .getAlbumsByUserId(userId)
                .then()
                .statusCode(200)
                .body("size()", greaterThan(0))
                .body("userId", everyItem(equalTo(userId)));
    }

    @Test(description = "GET /albums/{id}/photos returns photos that all reference the parent album")
    @Story("Album/photo relationship")
    @Severity(NORMAL)
    @Description("Validates the nested-route relationship between an album and its photos.")
    public void getPhotosForAlbum_allBelongToParentAlbum() {
        int albumId = 1;
        albumsClient
                .getPhotosForAlbum(albumId)
                .then()
                .statusCode(200)
                .body("size()", greaterThan(0))
                .body("albumId", everyItem(equalTo(albumId)))
                .body("[0].url", not(emptyOrNullString()));
    }
}