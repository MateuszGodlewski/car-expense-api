package com.carexpense.api.common;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CurrentUserProvider {
    public static final UUID DEFAULT_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    public UUID getCurrentUserId() {
        return DEFAULT_USER_ID;
    }
}