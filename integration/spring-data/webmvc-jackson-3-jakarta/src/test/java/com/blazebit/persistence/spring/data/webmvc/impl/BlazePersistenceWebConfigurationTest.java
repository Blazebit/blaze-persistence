/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.spring.data.webmvc.impl;

import com.blazebit.persistence.Criteria;
import com.blazebit.persistence.spring.data.repository.KeysetPageable;
import com.blazebit.persistence.spring.data.webmvc.EntityViewId;
import com.blazebit.persistence.spring.data.webmvc.KeysetConfig;
import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.EntityViewManager;
import com.blazebit.persistence.view.EntityViews;
import com.blazebit.persistence.view.IdMapping;
import com.blazebit.persistence.view.UpdatableEntityView;
import com.blazebit.persistence.view.spi.EntityViewConfiguration;
import com.fasterxml.jackson.annotation.JsonView;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

public class BlazePersistenceWebConfigurationTest {

    private static AnnotationConfigWebApplicationContext context;
    private static MockMvc mockMvc;

    @BeforeClass
    public static void setup() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestConfiguration.class);
        context.refresh();
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @AfterClass
    public static void tearDown() {
        context.close();
    }

    @Test
    public void testIdFromPathVariable() throws Exception {
        assertEquals("7:x:2", ok(put("/views/7"), "{\"name\":\"x\",\"children\":[{\"id\":1},{\"id\":2}]}"));
    }

    @Test
    public void testIdFromBody() throws Exception {
        assertEquals("3:x:1", ok(put("/views"), "{\"id\":3,\"name\":\"x\",\"children\":[{\"id\":1}]}"));
    }

    @Test
    public void testList() throws Exception {
        assertEquals("2/3:x:1", ok(put("/views/list"), "[{\"id\":3,\"name\":\"x\",\"children\":[{\"id\":1}]},{\"id\":4}]"));
    }

    @Test
    public void testJsonView() throws Exception {
        // The name is not part of the active JSON view
        assertEquals("3:null", ok(put("/views/json-view"), "{\"id\":3,\"name\":\"x\",\"visible\":\"ignored\"}"));
    }

    @Test
    public void testMalformedBody() throws Exception {
        MvcResult result = perform(put("/views/7"), "{\"name\":");
        assertEquals(400, result.getResponse().getStatus());
        assertTrue(result.getResolvedException() instanceof HttpMessageNotReadableException);
    }

    @Test
    public void testNonEntityViewIsLeftToOtherConverters() throws Exception {
        assertEquals("b", ok(post("/plain"), "{\"value\":\"b\"}"));
    }

    @Test
    public void testKeysetPageable() throws Exception {
        MockHttpServletRequestBuilder request = get("/keyset").param("page", "1").param("size", "10").param("sort", "id,asc", "name,asc")
                .param("prevPage", "0").param("prevSize", "10")
                .param("lowest", "{\"id\":5,\"name\":\"a\"}").param("highest", "{\"id\":9,\"name\":\"b\"}");
        assertEquals("10:[5, a]:[9, b]", ok(request, null));
    }

    private static String ok(MockHttpServletRequestBuilder request, String body) throws Exception {
        MvcResult result = perform(request, body);
        assertEquals(String.valueOf(result.getResolvedException()), 200, result.getResponse().getStatus());
        return result.getResponse().getContentAsString();
    }

    private static MvcResult perform(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(body == null ? request : request.contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
    }

    @EntityView(SomeEntity.class)
    public interface NameView {
        @IdMapping
        Long getId();
        String getName();
    }

    @EntityView(SomeEntity.class)
    @UpdatableEntityView
    public interface UpdateView {
        @IdMapping
        Long getId();
        String getName();
        void setName(String name);
        Set<NameView> getChildren();
        void setChildren(Set<NameView> children);
    }

    @EntityView(SomeEntity.class)
    @UpdatableEntityView
    public interface JsonViewUpdateView {
        @IdMapping
        @JsonView(Public.class)
        Long getId();
        @JsonView(Internal.class)
        String getName();
        @JsonView(Internal.class)
        void setName(String name);
    }

    public interface Public {
    }

    public interface Internal {
    }

    public static class Plain {
        public String value;
    }

    @Configuration
    @EnableWebMvc
    @Import(BlazePersistenceWebConfiguration.class)
    static class TestConfiguration {

        @Bean
        EntityManagerFactory entityManagerFactory() {
            return Persistence.createEntityManagerFactory("Test");
        }

        @Bean
        EntityViewManager entityViewManager(EntityManagerFactory entityManagerFactory) {
            EntityViewConfiguration configuration = EntityViews.createDefaultConfiguration();
            configuration.addEntityView(NameView.class);
            configuration.addEntityView(UpdateView.class);
            configuration.addEntityView(JsonViewUpdateView.class);
            return configuration.createEntityViewManager(Criteria.getDefault().createCriteriaBuilderFactory(entityManagerFactory));
        }

        @Bean
        TestController testController() {
            return new TestController();
        }
    }

    @RestController
    static class TestController {

        @PutMapping("/views/{id}")
        String updateWithPathId(@EntityViewId("id") @RequestBody UpdateView view) {
            return describe(view);
        }

        @PutMapping("/views")
        String update(@RequestBody UpdateView view) {
            return describe(view);
        }

        @PutMapping("/views/list")
        String updateAll(@RequestBody List<UpdateView> views) {
            return views.size() + "/" + describe(views.get(0));
        }

        @PutMapping("/views/json-view")
        String updateJsonView(@RequestBody @JsonView(Public.class) JsonViewUpdateView view) {
            return view.getId() + ":" + view.getName();
        }

        @PostMapping("/plain")
        String plain(@RequestBody Plain plain) {
            return plain.value;
        }

        @GetMapping("/keyset")
        String keyset(@KeysetConfig(SomeEntity.class) KeysetPageable pageable) {
            return pageable.getPageSize() + ":" + Arrays.toString(pageable.getKeysetPage().getLowest().getTuple())
                    + ":" + Arrays.toString(pageable.getKeysetPage().getHighest().getTuple());
        }

        private static String describe(UpdateView view) {
            return view.getId() + ":" + view.getName() + ":" + view.getChildren().size();
        }
    }
}
