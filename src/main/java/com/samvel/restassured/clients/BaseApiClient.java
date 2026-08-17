package com.samvel.restassured.clients;

import com.samvel.restassured.specs.RequestSpecFactory;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BaseApiClient {

    private static final Logger log = LoggerFactory.getLogger(BaseApiClient.class);

    protected RequestSpecification spec() {
        return RestAssured.given().spec(RequestSpecFactory.defaultSpec());
    }

    protected Response get(String path, Object... pathParams) {
        log.info("GET {}", path);
        return spec().get(path, pathParams);
    }

    protected Response get(String path, java.util.Map<String, ?> queryParams, Object... pathParams) {
        log.info("GET {} params={}", path, queryParams);
        return spec().queryParams(queryParams).get(path, pathParams);
    }

    protected Response post(String path, Object body, Object... pathParams) {
        log.info("POST {}", path);
        return spec().body(body).post(path, pathParams);
    }

    protected Response put(String path, Object body, Object... pathParams) {
        log.info("PUT {}", path);
        return spec().body(body).put(path, pathParams);
    }

    protected Response patch(String path, Object body, Object... pathParams) {
        log.info("PATCH {}", path);
        return spec().body(body).patch(path, pathParams);
    }

    protected Response delete(String path, Object... pathParams) {
        log.info("DELETE {}", path);
        return spec().delete(path, pathParams);
    }
}