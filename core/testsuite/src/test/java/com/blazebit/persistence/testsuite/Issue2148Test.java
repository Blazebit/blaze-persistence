/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.testsuite;

import com.blazebit.persistence.CriteriaBuilder;
import com.blazebit.persistence.testsuite.base.jpa.category.NoDatanucleus;
import com.blazebit.persistence.testsuite.base.jpa.category.NoEclipselink;
import com.blazebit.persistence.testsuite.base.jpa.category.NoMySQLOld;
import com.blazebit.persistence.testsuite.base.jpa.category.NoOpenJPA;
import com.blazebit.persistence.testsuite.entity.Document;
import com.blazebit.persistence.testsuite.entity.IdHolderCTE;
import com.blazebit.persistence.testsuite.entity.Person;
import org.junit.Before;
import org.junit.Test;
import org.junit.experimental.categories.Category;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class Issue2148Test extends AbstractCoreTest {

    private Document doc1;
    private Document doc2;

    @Override
    protected Class<?>[] getEntityClasses() {
        return concat(super.getEntityClasses(), IdHolderCTE.class);
    }

    @Before
    public void setUp() {
        cleanDatabase();
        Person owner = new Person("P1");
        doc1 = new Document("D1", owner);
        doc2 = new Document("D2", owner);
        em.persist(owner);
        em.persist(doc1);
        em.persist(doc2);
        em.flush();
    }

    @Test
    @Category({ NoDatanucleus.class, NoEclipselink.class, NoOpenJPA.class, NoMySQLOld.class })
    public void testEndSetWithInCte() {
        CriteriaBuilder<IdHolderCTE> cb = cbf.create(em, IdHolderCTE.class)
                .withStartSet(IdHolderCTE.class, false)
                        .from(Document.class, "d1")
                        .bind("id").select("d1.id")
                        .where("d1.name").eqLiteral("D1")
                    .endSetWith().endSet()
                    .unionAll()
                        .from(Document.class, "d2")
                        .bind("id").select("d2.id")
                        .where("d2.name").eqLiteral("D2")
                .endSet()
                .end();

        String expected = "WITH IdHolderCTE(id) AS(\n"
                + "SELECT d1.id FROM Document d1 WHERE d1.name = 'D1'\n"
                + "UNION ALL\n"
                + "SELECT d2.id FROM Document d2 WHERE d2.name = 'D2'\n"
                + ")\n"
                + "SELECT idHolderCTE FROM IdHolderCTE idHolderCTE";
        assertEquals(expected, cb.getQueryString());
        List<IdHolderCTE> result = cb.getResultList();
        assertEquals(2, result.size());
        List<Long> ids = Arrays.asList(result.get(0).getId(), result.get(1).getId());
        assertTrue(ids.containsAll(Arrays.asList(doc1.getId(), doc2.getId())));
    }

    @Test
    @Category({ NoDatanucleus.class, NoEclipselink.class, NoOpenJPA.class })
    public void testEndSetWithInSubquery() {
        CriteriaBuilder<Document> cb = cbf.create(em, Document.class, "d")
                .where("d.id").in()
                    .startSet()
                        .from(Document.class, "d1")
                        .select("d1.id")
                        .where("d1.name").eqLiteral("D1")
                    .endSetWith().endSet()
                    .unionAll()
                        .from(Document.class, "d2")
                        .select("d2.id")
                        .where("d2.name").eqLiteral("D2")
                .endSet()
                .end();

        String expected = "SELECT d FROM Document d WHERE d.id IN ("
                + "SELECT d1.id FROM Document d1 WHERE d1.name = 'D1'\n"
                + "UNION ALL\n"
                + "SELECT d2.id FROM Document d2 WHERE d2.name = 'D2')";
        assertEquals(expected, cb.getQueryString());
        List<Document> result = cb.getResultList();
        assertEquals(2, result.size());
        assertTrue(result.containsAll(Arrays.asList(doc1, doc2)));
    }
}
