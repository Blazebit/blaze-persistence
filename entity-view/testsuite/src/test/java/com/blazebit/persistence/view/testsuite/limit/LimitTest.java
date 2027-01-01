/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.view.testsuite.limit;

import com.blazebit.persistence.testsuite.base.jpa.category.NoDatanucleus;
import com.blazebit.persistence.testsuite.base.jpa.category.NoEclipselink;
import com.blazebit.persistence.testsuite.base.jpa.category.NoH2;
import com.blazebit.persistence.testsuite.base.jpa.category.NoHibernate42;
import com.blazebit.persistence.testsuite.base.jpa.category.NoHibernate43;
import com.blazebit.persistence.testsuite.base.jpa.category.NoHibernate50;
import com.blazebit.persistence.testsuite.base.jpa.category.NoHibernate51;
import com.blazebit.persistence.testsuite.base.jpa.category.NoHibernate60;
import com.blazebit.persistence.testsuite.base.jpa.category.NoMySQLOld;
import com.blazebit.persistence.testsuite.base.jpa.category.NoOpenJPA;
import com.blazebit.persistence.testsuite.entity.Document;
import com.blazebit.persistence.testsuite.entity.Person;
import com.blazebit.persistence.testsuite.tx.TxVoidWork;
import com.blazebit.persistence.view.ConfigurationProperties;
import com.blazebit.persistence.view.CorrelationBuilder;
import com.blazebit.persistence.view.CorrelationProvider;
import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.EntityViewManager;
import com.blazebit.persistence.view.EntityViewSetting;
import com.blazebit.persistence.view.EntityViews;
import com.blazebit.persistence.view.FetchStrategy;
import com.blazebit.persistence.view.Limit;
import com.blazebit.persistence.view.MappingCorrelated;
import com.blazebit.persistence.view.spi.EntityViewConfiguration;
import com.blazebit.persistence.view.testsuite.AbstractEntityViewTest;
import com.blazebit.persistence.view.testsuite.limit.model.DocumentLimitView;
import com.blazebit.persistence.view.testsuite.limit.model.PersonLimitJoinExpressionView;
import com.blazebit.persistence.view.testsuite.limit.model.PersonLimitJoinView;
import com.blazebit.persistence.view.testsuite.limit.model.PersonLimitMultisetView;
import com.blazebit.persistence.view.testsuite.limit.model.PersonLimitSelectView;
import com.blazebit.persistence.view.testsuite.limit.model.PersonLimitSubselectView;
import com.blazebit.persistence.view.testsuite.limit.model.PersonLimitView;
import org.junit.Test;
import org.junit.experimental.categories.Category;

import javax.persistence.EntityManager;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 *
 * @author Christian Beikov
 * @since 1.5.0
 */
public class LimitTest extends AbstractEntityViewTest {

    @Override
    public void setUpOnce() {
        cleanDatabase();
        transactional(new TxVoidWork() {
            @Override
            public void work(EntityManager em) {
                Person o1 = new Person("pers1");
                Document doc1 = new Document("doc1", o1);
                doc1.setAge(10);
                Document doc2 = new Document("doc2", o1);
                doc2.setAge(5);
                Document doc3 = new Document("doc3", o1);
                doc3.setAge(10);

                em.persist(o1);
                em.persist(doc1);
                em.persist(doc2);
                em.persist(doc3);
            }
        });
    }

    @Test
//    @Category({ NoMySQLOld.class, NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class })
    // MySQL before 8 didn't support lateral joins which are required here
    // EclipseLink, Datanucleus and OpenJPA don't support extended SQL
    // NOTE: Hibernate 6.3 bug: https://hibernate.atlassian.net/browse/HHH-17386
    @Category({ NoMySQLOld.class, NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class, NoHibernate60.class })
    public void testLimitMultiset() {
        test(PersonLimitMultisetView.class, null);
    }

    @Test
    @Category({ NoHibernate42.class, NoHibernate43.class, NoHibernate50.class, NoHibernate51.class, NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class })
    // We need a left entity join for this so Hibernate < 5.1 can't be used
    // MySQL before 8 didn't support lateral and also don't support correlated LIMIT subqueries in quantified predicates
    // EclipseLink doesn't support subqueries in functions which is required for LIMIT
    // Datanucleus fails because of a NPE?
    // OpenJPA has no function support
    public void testLimitJoin() {
        test(PersonLimitJoinView.class, null);
        test(PersonLimitEntityTypeJoinView.class, null);
    }

    @Test
//    @Category({ NoHibernate42.class, NoHibernate43.class, NoHibernate50.class, NoHibernate51.class, NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class })
    // We need a left entity join for this so Hibernate < 5.1 can't be used
    // MySQL before 8 didn't support lateral and also don't support correlated LIMIT subqueries in quantified predicates
    // EclipseLink doesn't support subqueries in functions which is required for LIMIT
    // Datanucleus fails because of a NPE?
    // OpenJPA has no function support
    // NOTE: Hibernate 6.3 bug: https://hibernate.atlassian.net/browse/HHH-17386
    @Category({ NoHibernate42.class, NoHibernate43.class, NoHibernate50.class, NoHibernate51.class, NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class, NoHibernate60.class })
    public void testLimitJoinExpression() {
        test(PersonLimitJoinExpressionView.class, null);
    }

    @Test
    @Category({ NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class })
    // EclipseLink doesn't support subqueries in functions which is required for LIMIT
    // Datanucleus fails because of a NPE?
    // OpenJPA has no function support
    public void testLimitSelectBatch1() {
        test(PersonLimitSelectView.class, 1);
    }

    @Test
    @Category({ NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class })
    // MySQL before 8 didn't support lateral and also don't support correlated LIMIT subqueries in quantified predicates
    // EclipseLink doesn't support subqueries in functions which is required for LIMIT
    // Datanucleus fails because of a NPE?
    // OpenJPA has no function support
    public void testLimitSelectBatch2() {
        test(PersonLimitSelectView.class, 2);
        test(PersonLimitEntityTypeSelectView.class, 2);
    }

    @Test
    @Category({ NoHibernate42.class, NoHibernate43.class, NoHibernate50.class, NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class })
    // Hibernate before 5.1 rejects WITH clauses referencing two different FROM elements
    public void testLimitSelectBatch2Path() {
        test(PersonLimitPathSelectView.class, 2);
    }

    @Test
    @Category({ NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class })
    // MySQL before 8 didn't support lateral and also don't support correlated LIMIT subqueries in quantified predicates
    // EclipseLink doesn't support subqueries in functions which is required for LIMIT
    // Datanucleus fails because of a NPE?
    // OpenJPA has no function support
    public void testLimitSubselect() {
        test(PersonLimitSubselectView.class, null);
    }

    @Test
    @Category({ NoHibernate42.class, NoHibernate43.class, NoHibernate50.class, NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class })
    // Hibernate before 5.1 rejects WITH clauses referencing two different FROM elements
    public void testLimitSubselectPath() {
        test(PersonLimitPathSubselectView.class, null);
    }

    @Test
    @Category({ NoMySQLOld.class, NoEclipselink.class, NoDatanucleus.class, NoOpenJPA.class })
    // The EntityType overload checks for lateral or LIMIT support even with a limit of one.
    public void testLimitSubselectEntityType() {
        test(PersonLimitEntityTypeSubselectView.class, null);
    }

    private void test(Class<? extends PersonLimitView> clazz, Integer batchSize) {
        EntityViewManager evm = build(DocumentLimitView.class, clazz);
        if (batchSize == null) {
            batchSize = 1;
        }
        String prop = ConfigurationProperties.DEFAULT_BATCH_SIZE + ".ownedDocuments";
        List<? extends PersonLimitView> list = evm.applySetting(EntityViewSetting.create(clazz).withProperty(prop, batchSize), cbf.create(em, Person.class, "p")).getResultList();
        assertEquals(1, list.size());
        assertEquals(1, list.get(0).getOwnedDocuments().size());
        assertEquals("doc2", list.get(0).getOwnedDocuments().get(0).getName());
    }

    @EntityView(Person.class)
    public interface PersonLimitEntityTypeJoinView extends PersonLimitView {

        @Limit(limit = "1", order = {"age", "id"})
        @MappingCorrelated(correlationBasis = "this", correlator = DocumentEntityTypeCorrelationProvider.class, fetch = FetchStrategy.JOIN)
        public List<DocumentLimitView> getOwnedDocuments();
    }

    @EntityView(Person.class)
    public interface PersonLimitEntityTypeSelectView extends PersonLimitView {

        @Limit(limit = "1", order = {"age", "id"})
        @MappingCorrelated(correlationBasis = "this", correlator = DocumentEntityTypeCorrelationProvider.class, fetch = FetchStrategy.SELECT)
        public List<DocumentLimitView> getOwnedDocuments();
    }

    @EntityView(Person.class)
    public interface PersonLimitEntityTypeSubselectView extends PersonLimitView {

        @Limit(limit = "1", order = {"age", "id"})
        @MappingCorrelated(correlationBasis = "this", correlator = DocumentEntityTypeCorrelationProvider.class, fetch = FetchStrategy.SUBSELECT)
        public List<DocumentLimitView> getOwnedDocuments();
    }

    @EntityView(Person.class)
    public interface PersonLimitPathSelectView extends PersonLimitView {

        @Limit(limit = "1", order = {"age", "id"})
        @MappingCorrelated(correlationBasis = "this", correlator = DocumentPathCorrelationProvider.class, fetch = FetchStrategy.SELECT)
        public List<DocumentLimitView> getOwnedDocuments();
    }

    @EntityView(Person.class)
    public interface PersonLimitPathSubselectView extends PersonLimitView {

        @Limit(limit = "1", order = {"age", "id"})
        @MappingCorrelated(correlationBasis = "this", correlator = DocumentPathCorrelationProvider.class, fetch = FetchStrategy.SUBSELECT)
        public List<DocumentLimitView> getOwnedDocuments();
    }

    public static class DocumentEntityTypeCorrelationProvider implements CorrelationProvider {

        @Override
        public void applyCorrelation(CorrelationBuilder correlationBuilder, String correlationExpression) {
            correlationBuilder.correlate(emf.getMetamodel().entity(Document.class))
                .on(correlationBuilder.getCorrelationAlias() + ".owner").eqExpression(correlationExpression)
                .end();
        }
    }

    public static class DocumentPathCorrelationProvider implements CorrelationProvider {

        @Override
        public void applyCorrelation(CorrelationBuilder correlationBuilder, String correlationExpression) {
            correlationBuilder.correlate(correlationExpression + ".ownedDocuments").end();
        }
    }
}
