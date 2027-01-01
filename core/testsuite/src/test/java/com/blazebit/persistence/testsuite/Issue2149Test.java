/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.testsuite;

import com.blazebit.persistence.CriteriaBuilder;
import com.blazebit.persistence.testsuite.base.jpa.category.NoDatanucleus;
import com.blazebit.persistence.testsuite.base.jpa.category.NoEclipselink;
import com.blazebit.persistence.testsuite.base.jpa.category.NoFirebird;
import com.blazebit.persistence.testsuite.base.jpa.category.NoH2;
import com.blazebit.persistence.testsuite.base.jpa.category.NoMSSQL;
import com.blazebit.persistence.testsuite.base.jpa.category.NoMySQL;
import com.blazebit.persistence.testsuite.base.jpa.category.NoOpenJPA;
import com.blazebit.persistence.testsuite.base.jpa.category.NoOracle;
import com.blazebit.persistence.testsuite.base.jpa.category.NoSQLite;
import com.blazebit.persistence.testsuite.entity.Document;
import com.blazebit.persistence.testsuite.entity.IdHolderCTE;
import com.blazebit.persistence.testsuite.entity.Person;
import org.junit.Test;
import org.junit.experimental.categories.Category;

import static org.junit.Assert.assertEquals;

public class Issue2149Test extends AbstractCoreTest {

    @Override
    protected Class<?>[] getEntityClasses() {
        return concat(super.getEntityClasses(), IdHolderCTE.class);
    }

    @Test
    @Category({ NoH2.class, NoOracle.class, NoMSSQL.class, NoSQLite.class, NoFirebird.class, NoMySQL.class, NoDatanucleus.class, NoEclipselink.class, NoOpenJPA.class })
    public void testCopyUpdateReturningCte() {
        cleanDatabase();
        Person owner = new Person("P1");
        Document doc = new Document("D1", owner);
        em.persist(owner);
        em.persist(doc);
        em.flush();

        CriteriaBuilder<Long> cb = cbf.create(em, Long.class)
                .withReturning(IdHolderCTE.class)
                    .update(Document.class, "d")
                    .set("name", "NewD1")
                    .set("age", 1L)
                    .returning("id", "id")
                .end()
                .from(IdHolderCTE.class, "c")
                .select("c.id");

        CriteriaBuilder<Long> copy = cb.copy(Long.class).select("c.id");
        assertEquals(cb.getQueryString(), copy.getQueryString());
        assertEquals(doc.getId(), copy.getSingleResult());
        em.refresh(doc);
        assertEquals("NewD1", doc.getName());
        assertEquals(1L, doc.getAge());
    }
}
