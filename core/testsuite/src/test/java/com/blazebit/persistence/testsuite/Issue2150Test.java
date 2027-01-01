/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.testsuite;

import com.blazebit.persistence.CriteriaBuilder;
import com.blazebit.persistence.testsuite.base.jpa.category.NoDatanucleus;
import com.blazebit.persistence.testsuite.base.jpa.category.NoEclipselink;
import com.blazebit.persistence.testsuite.base.jpa.category.NoOpenJPA;
import com.blazebit.persistence.testsuite.entity.RecursiveEntity;
import org.junit.Test;
import org.junit.experimental.categories.Category;

import static org.junit.Assert.assertEquals;

public class Issue2150Test extends AbstractCoreTest {

    @Override
    protected Class<?>[] getEntityClasses() {
        return new Class<?>[] { RecursiveEntity.class };
    }

    @Test
    @Category({ NoDatanucleus.class, NoEclipselink.class, NoOpenJPA.class })
    public void testFromEntitySubqueryWithDefaultAlias() {
        cleanDatabase();
        em.persist(new RecursiveEntity("root"));
        em.flush();
        em.clear();

        CriteriaBuilder<RecursiveEntity> cb = cbf.create(em, RecursiveEntity.class)
                .fromEntitySubquery(RecursiveEntity.class)
                .end();

        String expected = "SELECT recursiveEntity FROM RecursiveEntity("
                + "SELECT recursiveEntity.id, recursiveEntity.name, recursiveEntity.parent.id FROM RecursiveEntity recursiveEntity"
                + ") recursiveEntity(id, name, parent.id)";
        assertEquals(expected, cb.getQueryString());
        assertEquals("root", cb.getSingleResult().getName());
    }
}
