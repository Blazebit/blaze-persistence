/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.testsuite;

import com.blazebit.persistence.CriteriaBuilder;
import com.blazebit.persistence.KeysetPage;
import com.blazebit.persistence.PagedList;
import com.blazebit.persistence.PaginatedCriteriaBuilder;
import com.blazebit.persistence.testsuite.entity.Document;
import com.blazebit.persistence.testsuite.entity.Person;
import com.blazebit.persistence.testsuite.tx.TxVoidWork;
import org.junit.Test;

import javax.persistence.EntityManager;
import javax.persistence.Tuple;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Pagination of DISTINCT queries (#1967) and of queries with a HAVING clause (#616).
 *
 * Every paginated expectation is the corresponding slice of the unpaginated query result,
 * and the total size is the number of rows the unpaginated query returns.
 * The {@code baseline*} tests pin the unpaginated results and already pass without the feature.
 */
public class PaginationDistinctHavingTest extends AbstractCoreTest {

    private enum Mode {
        DEFAULT,
        SEPARATE_COUNT_QUERY,
        NO_COUNT_QUERY
    }

    @Override
    public void setUpOnce() {
        cleanDatabase();
        transactional(new TxVoidWork() {
            @Override
            public void work(EntityManager em) {
                Person karl = new Person("Karl");
                Person moritz = new Person("Moritz");
                // A person can be the contact of one document only
                Person ann = new Person("Ann");
                Person bob = new Person("Bob");
                Person cid = new Person("Cid");
                Person dan = new Person("Dan");
                Person eve = new Person("Eve");
                Person zed = new Person("Zed");
                for (Person p : Arrays.asList(karl, moritz, ann, bob, cid, dan, eve, zed)) {
                    em.persist(p);
                }

                Document doc1 = doc("doc1", karl, 10);
                Document doc2 = doc("doc2", karl, 10);
                Document doc3 = doc("doc3", karl, 20);
                Document doc4 = doc("doc4", moritz, 10);
                Document doc5 = doc("doc5", moritz, 20);
                Document doc6 = doc("doc6", moritz, 30);
                Document doc7 = doc("doc7", moritz, 30);

                doc1.getContacts().put(1, ann);
                doc1.getContacts().put(2, bob);
                doc4.getContacts().put(1, zed);
                doc6.getContacts().put(1, cid);
                doc6.getContacts().put(2, dan);
                doc6.getContacts().put(3, eve);

                for (Document d : Arrays.asList(doc1, doc2, doc3, doc4, doc5, doc6, doc7)) {
                    em.persist(d);
                }
            }
        });
    }

    private static Document doc(String name, Person owner, long age) {
        Document d = new Document(name);
        d.setOwner(owner);
        d.setAge(age);
        return d;
    }

    // ---------------------------------------------------------------------------------------------
    // Scenarios: each returns a fresh, unpaginated builder
    // ---------------------------------------------------------------------------------------------

    /** 7 documents, 2 distinct owner names. */
    private CriteriaBuilder<Tuple> distinctOwnerNames() {
        return cbf.create(em, Tuple.class).from(Document.class, "d")
                .select("d.owner.name").distinct()
                .orderByAsc("d.owner.name");
    }

    /** 7 documents, 3 distinct ages. */
    private CriteriaBuilder<Tuple> distinctAges() {
        return cbf.create(em, Tuple.class).from(Document.class, "d")
                .select("d.age").distinct()
                .orderByAsc("d.age");
    }

    /** 7 documents, 5 distinct (owner name, age) pairs. */
    private CriteriaBuilder<Tuple> distinctOwnerNameAndAge() {
        return cbf.create(em, Tuple.class).from(Document.class, "d")
                .select("d.owner.name").select("d.age").distinct()
                .orderByAsc("d.owner.name").orderByAsc("d.age");
    }

    /** The inner join produces 6 rows for 3 documents. */
    private CriteriaBuilder<Tuple> distinctNamesOverCollectionJoin() {
        return cbf.create(em, Tuple.class).from(Document.class, "d")
                .innerJoin("d.contacts", "c")
                .select("d.name").distinct()
                .orderByAsc("d.name");
    }

    /** Like {@link #distinctNamesOverCollectionJoin()} but restricted through the joined alias: 5 rows for 2 documents. */
    private CriteriaBuilder<Tuple> distinctNamesOverFilteredCollectionJoin() {
        return cbf.create(em, Tuple.class).from(Document.class, "d")
                .innerJoin("d.contacts", "c")
                .where("c.name").notEq("Zed")
                .select("d.name").distinct()
                .orderByAsc("d.name");
    }

    /** Entity select; the inner join produces 6 rows for 3 documents. */
    private CriteriaBuilder<Document> distinctEntitiesOverCollectionJoin() {
        return cbf.create(em, Document.class).from(Document.class, "d")
                .innerJoin("d.contacts", "c")
                .distinct()
                .orderByAsc("d.name").orderByAsc("d.id");
    }

    /** Entity select with a fetched collection; 7 documents, 10 rows after the left join fetch. */
    private CriteriaBuilder<Document> distinctEntitiesWithCollectionFetch() {
        return cbf.create(em, Document.class).from(Document.class, "d")
                .distinct()
                .fetch("contacts")
                .orderByAsc("d.name").orderByAsc("d.id");
    }

    /** Karl owns 3 documents, Moritz 4. */
    private CriteriaBuilder<Tuple> ownersHavingCountGreaterThan(long count) {
        return cbf.create(em, Tuple.class).from(Document.class, "d")
                .select("d.owner.name").select("COUNT(d.id)")
                .groupBy("d.owner.name")
                .having("COUNT(d.id)").gt(count)
                .orderByAsc("d.owner.name");
    }

    /** Ages 10, 20, 30 have 3, 2, 2 documents. */
    private CriteriaBuilder<Tuple> agesHavingCountEqualTo(long count) {
        return cbf.create(em, Tuple.class).from(Document.class, "d")
                .select("d.age").select("COUNT(d.id)")
                .groupBy("d.age")
                .having("COUNT(d.id)").eq(count)
                .orderByAsc("d.age");
    }

    /** Without doc7 both owners have exactly 3 documents. */
    private CriteriaBuilder<Tuple> ownersWhereAndHaving() {
        return cbf.create(em, Tuple.class).from(Document.class, "d")
                .where("d.name").notEq("doc7")
                .select("d.owner.name").select("COUNT(d.id)")
                .groupBy("d.owner.name")
                .having("COUNT(d.id)").ge(3L)
                .orderByAsc("d.owner.name");
    }

    /** doc1 has 2 contacts, doc4 has 1, doc6 has 3, the others none. */
    private CriteriaBuilder<Tuple> documentsHavingAtLeastTwoContacts() {
        return cbf.create(em, Tuple.class).from(Document.class, "d")
                .leftJoin("d.contacts", "c")
                .select("d.name").select("COUNT(c.id)")
                .groupBy("d.name")
                .having("COUNT(c.id)").ge(2L)
                .orderByAsc("d.name");
    }

    /** Plain aggregate pagination without HAVING, which is supported already. */
    private CriteriaBuilder<Tuple> ownersGrouped() {
        return cbf.create(em, Tuple.class).from(Document.class, "d")
                .select("d.owner.name").select("COUNT(d.id)")
                .groupBy("d.owner.name")
                .orderByAsc("d.owner.name");
    }

    // ---------------------------------------------------------------------------------------------
    // Baselines: unpaginated results, pass with and without the feature
    // ---------------------------------------------------------------------------------------------

    @Test
    public void baselineUnpaginatedDistinctResults() {
        assertEquals(Arrays.asList("Karl", "Moritz"), render(distinctOwnerNames().getResultList(), TUPLE));
        assertEquals(Arrays.asList("10", "20", "30"), render(distinctAges().getResultList(), TUPLE));
        assertEquals(Arrays.asList("Karl|10", "Karl|20", "Moritz|10", "Moritz|20", "Moritz|30"), render(distinctOwnerNameAndAge().getResultList(), TUPLE));
        assertEquals(Arrays.asList("doc1", "doc4", "doc6"), render(distinctNamesOverCollectionJoin().getResultList(), TUPLE));
        assertEquals(Arrays.asList("doc1", "doc6"), render(distinctNamesOverFilteredCollectionJoin().getResultList(), TUPLE));
        assertEquals(Arrays.asList("doc1", "doc4", "doc6"), render(distinctEntitiesOverCollectionJoin().getResultList(), DOCUMENT));
        assertEquals(Arrays.asList("doc1", "doc2", "doc3", "doc4", "doc5", "doc6", "doc7"), render(distinctEntitiesWithCollectionFetch().getResultList(), DOCUMENT));
    }

    @Test
    public void baselineUnpaginatedHavingResults() {
        assertEquals(Arrays.asList("Moritz|4"), render(ownersHavingCountGreaterThan(3L).getResultList(), TUPLE));
        assertEquals(Arrays.asList("Karl|3", "Moritz|4"), render(ownersHavingCountGreaterThan(2L).getResultList(), TUPLE));
        assertEquals(Collections.<String>emptyList(), render(ownersHavingCountGreaterThan(100L).getResultList(), TUPLE));
        assertEquals(Arrays.asList("20|2", "30|2"), render(agesHavingCountEqualTo(2L).getResultList(), TUPLE));
        assertEquals(Arrays.asList("Karl|3", "Moritz|3"), render(ownersWhereAndHaving().getResultList(), TUPLE));
        assertEquals(Arrays.asList("doc1|2", "doc6|3"), render(documentsHavingAtLeastTwoContacts().getResultList(), TUPLE));
    }

    @Test
    public void baselineAggregatePaginationWithoutHaving() {
        assertOffsetPages(this::ownersGrouped, TUPLE, Arrays.asList("Karl|3", "Moritz|4"), 1);
        assertKeysetWalk(this::ownersGrouped, TUPLE, Arrays.asList("Karl|3", "Moritz|4"), 1);
    }

    // ---------------------------------------------------------------------------------------------
    // DISTINCT
    // ---------------------------------------------------------------------------------------------

    @Test
    public void distinctScalarOffsetPages() {
        assertOffsetPages(this::distinctOwnerNames, TUPLE, Arrays.asList("Karl", "Moritz"), 1);
        assertOffsetPages(this::distinctAges, TUPLE, Arrays.asList("10", "20", "30"), 2);
    }

    @Test
    public void distinctScalarPageLargerThanResult() {
        assertOffsetPages(this::distinctAges, TUPLE, Arrays.asList("10", "20", "30"), 10);
    }

    @Test
    public void distinctTupleOffsetPages() {
        assertOffsetPages(this::distinctOwnerNameAndAge, TUPLE, Arrays.asList("Karl|10", "Karl|20", "Moritz|10", "Moritz|20", "Moritz|30"), 2);
    }

    @Test
    public void distinctScalarKeysetWalk() {
        assertKeysetWalk(this::distinctAges, TUPLE, Arrays.asList("10", "20", "30"), 1);
    }

    @Test
    public void distinctTupleKeysetWalk() {
        assertKeysetWalk(this::distinctOwnerNameAndAge, TUPLE, Arrays.asList("Karl|10", "Karl|20", "Moritz|10", "Moritz|20", "Moritz|30"), 2);
    }

    @Test
    public void distinctOverCollectionJoinCountsDistinctRows() {
        assertOffsetPages(this::distinctNamesOverCollectionJoin, TUPLE, Arrays.asList("doc1", "doc4", "doc6"), 1);
        assertOffsetPages(this::distinctNamesOverCollectionJoin, TUPLE, Arrays.asList("doc1", "doc4", "doc6"), 2);
    }

    @Test
    public void distinctOverFilteredCollectionJoin() {
        assertOffsetPages(this::distinctNamesOverFilteredCollectionJoin, TUPLE, Arrays.asList("doc1", "doc6"), 1);
    }

    @Test
    public void distinctEntitiesOverCollectionJoinOffsetPages() {
        assertOffsetPages(this::distinctEntitiesOverCollectionJoin, DOCUMENT, Arrays.asList("doc1", "doc4", "doc6"), 2);
    }

    @Test
    public void distinctEntitiesOverCollectionJoinKeysetWalk() {
        assertKeysetWalk(this::distinctEntitiesOverCollectionJoin, DOCUMENT, Arrays.asList("doc1", "doc4", "doc6"), 1);
    }

    @Test
    public void distinctEntitiesWithCollectionFetchOffsetPages() {
        assertOffsetPages(this::distinctEntitiesWithCollectionFetch, DOCUMENT, Arrays.asList("doc1", "doc2", "doc3", "doc4", "doc5", "doc6", "doc7"), 2);
    }

    @Test
    public void distinctEntitiesWithCollectionFetchInitializesWholeCollection() {
        em.clear();
        PagedList<Document> page = distinctEntitiesWithCollectionFetch().page(4, 2).getResultList();
        assertEquals(Arrays.asList("doc5", "doc6"), render(page, DOCUMENT));
        assertEquals(7L, page.getTotalSize());
        assertTrue(emf.getPersistenceUnitUtil().isLoaded(page.get(1), "contacts"));
        assertEquals(0, page.get(0).getContacts().size());
        assertEquals(3, page.get(1).getContacts().size());
    }

    // ---------------------------------------------------------------------------------------------
    // HAVING
    // ---------------------------------------------------------------------------------------------

    @Test
    public void havingSinglePage() {
        assertOffsetPages(() -> ownersHavingCountGreaterThan(3L), TUPLE, Arrays.asList("Moritz|4"), 10);
    }

    @Test
    public void havingOffsetPages() {
        assertOffsetPages(() -> ownersHavingCountGreaterThan(2L), TUPLE, Arrays.asList("Karl|3", "Moritz|4"), 1);
        assertOffsetPages(() -> agesHavingCountEqualTo(2L), TUPLE, Arrays.asList("20|2", "30|2"), 1);
    }

    @Test
    public void havingKeysetWalk() {
        assertKeysetWalk(() -> ownersHavingCountGreaterThan(2L), TUPLE, Arrays.asList("Karl|3", "Moritz|4"), 1);
        assertKeysetWalk(() -> agesHavingCountEqualTo(2L), TUPLE, Arrays.asList("20|2", "30|2"), 1);
    }

    @Test
    public void havingThatExcludesEveryGroup() {
        for (Mode mode : Mode.values()) {
            PagedList<Tuple> page = configure(ownersHavingCountGreaterThan(100L).page(0, 5), mode).getResultList();
            assertEquals(mode.name(), 0, page.size());
            if (mode != Mode.NO_COUNT_QUERY) {
                assertEquals(mode.name(), 0L, page.getTotalSize());
            }
        }
    }

    @Test
    public void havingCombinedWithWhere() {
        assertOffsetPages(this::ownersWhereAndHaving, TUPLE, Arrays.asList("Karl|3", "Moritz|3"), 1);
    }

    @Test
    public void havingOverCollectionAggregateOffsetPages() {
        assertOffsetPages(this::documentsHavingAtLeastTwoContacts, TUPLE, Arrays.asList("doc1|2", "doc6|3"), 1);
    }

    @Test
    public void havingOverCollectionAggregateKeysetWalk() {
        assertKeysetWalk(this::documentsHavingAtLeastTwoContacts, TUPLE, Arrays.asList("doc1|2", "doc6|3"), 1);
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------

    private static final Function<Tuple, String> TUPLE = new Function<Tuple, String>() {
        @Override
        public String apply(Tuple tuple) {
            StringBuilder sb = new StringBuilder();
            for (Object o : tuple.toArray()) {
                if (sb.length() != 0) {
                    sb.append('|');
                }
                sb.append(o);
            }
            return sb.toString();
        }
    };

    private static final Function<Document, String> DOCUMENT = new Function<Document, String>() {
        @Override
        public String apply(Document document) {
            return document.getName();
        }
    };

    private static <T> List<String> render(List<T> list, Function<T, String> renderer) {
        List<String> rendered = new ArrayList<String>(list.size());
        for (T element : list) {
            rendered.add(renderer.apply(element));
        }
        return rendered;
    }

    private static <T> PaginatedCriteriaBuilder<T> configure(PaginatedCriteriaBuilder<T> builder, Mode mode) {
        switch (mode) {
            case SEPARATE_COUNT_QUERY:
                return builder.withInlineCountQuery(false);
            case NO_COUNT_QUERY:
                return builder.withCountQuery(false);
            default:
                return builder;
        }
    }

    /**
     * Walks all offset pages of the given size and expects every page to be the matching slice of
     * {@code expectedAll} and the total size to be {@code expectedAll.size()}.
     */
    private <T> void assertOffsetPages(Supplier<CriteriaBuilder<T>> query, Function<T, String> renderer, List<String> expectedAll, int pageSize) {
        for (Mode mode : Mode.values()) {
            for (int first = 0; first < expectedAll.size(); first += pageSize) {
                String label = mode + " page(" + first + ", " + pageSize + ")";
                PagedList<T> page = configure(query.get().page(first, pageSize), mode).getResultList();
                assertEquals(label, expectedAll.subList(first, Math.min(expectedAll.size(), first + pageSize)), render(page, renderer));
                if (mode != Mode.NO_COUNT_QUERY) {
                    assertEquals(label, (long) expectedAll.size(), page.getTotalSize());
                }
            }
        }
    }

    /**
     * Walks forward through all pages using the keyset page of the previous page.
     */
    private <T> void assertKeysetWalk(Supplier<CriteriaBuilder<T>> query, Function<T, String> renderer, List<String> expectedAll, int pageSize) {
        for (Mode mode : Mode.values()) {
            KeysetPage keysetPage = null;
            for (int first = 0; first < expectedAll.size(); first += pageSize) {
                String label = mode + " keyset page(" + first + ", " + pageSize + ")";
                PagedList<T> page = configure(query.get().page(keysetPage, first, pageSize), mode).getResultList();
                assertEquals(label, expectedAll.subList(first, Math.min(expectedAll.size(), first + pageSize)), render(page, renderer));
                if (mode != Mode.NO_COUNT_QUERY) {
                    assertEquals(label, (long) expectedAll.size(), page.getTotalSize());
                }
                keysetPage = page.getKeysetPage();
            }
        }
    }
}
