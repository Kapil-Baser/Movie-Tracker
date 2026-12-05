package com.example.movieapi.model;

import com.example.movieapi.entity.AppUser;

public interface AppUserPrincipal {
    AppUser getUser();
    Long getUserId();
}
