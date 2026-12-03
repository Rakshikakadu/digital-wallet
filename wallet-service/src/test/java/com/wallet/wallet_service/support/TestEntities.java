package com.wallet.wallet_service.support;

import org.springframework.test.util.ReflectionTestUtils;

public final class TestEntities {

    private TestEntities() {}

    /** Sets the database ID on an entity, which normally only the DB does. */
    public static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}