package com.samvel.restassured.clients;

import io.restassured.response.Response;

import java.util.Map;

public class AlbumsClient extends BaseApiClient {

    private static final String ALBUMS = "/albums";
    private static final String ALBUM_BY_ID = "/albums/{id}";
    private static final String PHOTOS_FOR_ALBUM = "/albums/{id}/photos";

    public Response getAlbums() {
        return get(ALBUMS);
    }

    public Response getAlbumById(int id) {
        return get(ALBUM_BY_ID, id);
    }

    public Response getAlbumsByUserId(int userId) {
        return get(ALBUMS, Map.of("userId", userId));
    }

    public Response getPhotosForAlbum(int albumId) {
        return get(PHOTOS_FOR_ALBUM, albumId);
    }
}