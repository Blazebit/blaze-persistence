/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.spring.data.webmvc.impl.json;

import com.blazebit.persistence.integration.jackson.EntityViewAwareObjectMapper;
import com.blazebit.persistence.integration.jackson.EntityViewIdValueAccessor;
import com.blazebit.persistence.view.EntityViewManager;
import org.springframework.core.ResolvableType;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.databind.json.JsonMapper;

/**
 * A read-only converter for request bodies that are entity views or collections of entity views.
 * Everything else is left to the regular converters.
 *
 * @author Christian Beikov
 * @author Eugen Mayer
 * @since 1.6.21
 */
public class EntityViewAwareJacksonJsonHttpMessageConverter extends JacksonJsonHttpMessageConverter {

    private final EntityViewAwareObjectMapper entityViewAwareObjectMapper;

    public EntityViewAwareJacksonJsonHttpMessageConverter(EntityViewManager entityViewManager, EntityViewIdValueAccessor entityViewIdValueAccessor, JsonMapper jsonMapper) {
        this(new EntityViewAwareObjectMapper(entityViewManager, jsonMapper, entityViewIdValueAccessor));
    }

    private EntityViewAwareJacksonJsonHttpMessageConverter(EntityViewAwareObjectMapper entityViewAwareObjectMapper) {
        // Rebuilding a JsonMapper always produces a JsonMapper again
        super((JsonMapper) entityViewAwareObjectMapper.getObjectMapper());
        this.entityViewAwareObjectMapper = entityViewAwareObjectMapper;
    }

    @Override
    public boolean canRead(ResolvableType type, MediaType mediaType) {
        return entityViewAwareObjectMapper.canRead(getJavaType(type.getType(), null)) && super.canRead(type, mediaType);
    }

    @Override
    public boolean canWrite(ResolvableType type, Class<?> valueClass, MediaType mediaType) {
        return false;
    }
}
