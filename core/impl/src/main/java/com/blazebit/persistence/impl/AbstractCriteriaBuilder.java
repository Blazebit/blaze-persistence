/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.impl;

import com.blazebit.persistence.BaseCriteriaBuilder;
import com.blazebit.persistence.parser.expression.ExpressionCopyContext;
import com.blazebit.persistence.spi.DbmsStatementType;
import com.blazebit.persistence.spi.SetOperationType;

import java.util.Map;

/**
 *
 * @param <T> The query result type
 * @param <X> The concrete builder type
 * @param <Z> The builder type that should be returned on set operations
 * @param <W> The builder type that should be returned on subquery set operations
 * @param <FinalSetReturn> The implementation type of the final set operation builder that owns this builder
 * @author Christian Beikov
 * @since 1.1.0
 */
public abstract class AbstractCriteriaBuilder<T, X extends BaseCriteriaBuilder<T, X>, Z, W, FinalSetReturn extends BaseFinalSetOperationCriteriaBuilderImpl<T, ?, ?>> extends AbstractCommonQueryBuilder<T, X, Z, W, FinalSetReturn> {
    
    protected final BuilderListener<Object> listener;
    protected final BuilderListenerImpl<Object> subListener;

    public AbstractCriteriaBuilder(MainQuery mainQuery, QueryContext queryContext, boolean isMainQuery, Class<T> clazz, String alias, BuilderListener<Object> listener, FinalSetReturn finalSetOperationBuilder) {
        super(mainQuery, queryContext, isMainQuery, DbmsStatementType.SELECT, clazz, alias, finalSetOperationBuilder);
        this.listener = listener;
        this.subListener = new BuilderListenerImpl<Object>();
    }

    public AbstractCriteriaBuilder(AbstractCommonQueryBuilder<T, ?, ?, ?, ?> builder, MainQuery mainQuery, QueryContext queryContext, Map<JoinManager, JoinManager> joinManagerMapping, ExpressionCopyContext copyContext) {
        super(builder, mainQuery, queryContext, joinManagerMapping, copyContext);
        this.listener = null;
        this.subListener = null;
    }

    public BuilderListenerImpl<Object> getSubListener() {
        return subListener;
    }

    protected FinalSetOperationCriteriaBuilderImpl<T> createFinal(SetOperationType operator, boolean nested) {
        boolean wasMainQuery = isMainQuery;
        this.isMainQuery = false;
        BuilderListener<Object> newListener = finalSetOperationBuilder == null ? null : finalSetOperationBuilder.getSubListener();

        return new FinalSetOperationCriteriaBuilderImpl<T>(mainQuery, queryContext, wasMainQuery, resultType, operator, nested, newListener);
    }

    protected <Y> OngoingFinalSetOperationCriteriaBuilderImpl<T, Y> createOngoingFinal(SetOperationType operator, boolean nested) {
        boolean wasMainQuery = isMainQuery;
        this.isMainQuery = false;
        BuilderListener<Object> newListener = finalSetOperationBuilder == null ? null : finalSetOperationBuilder.getSubListener();

        return new OngoingFinalSetOperationCriteriaBuilderImpl<T, Y>(mainQuery, queryContext, wasMainQuery, resultType, operator, nested, newListener);
    }

    protected LeafOngoingSetOperationCriteriaBuilderImpl<T> createLeaf(FinalSetOperationCriteriaBuilderImpl<T> finalSetOperationBuilder) {
        BuilderListener<Object> newListener = finalSetOperationBuilder.getSubListener();
        LeafOngoingSetOperationCriteriaBuilderImpl<T> next = new LeafOngoingSetOperationCriteriaBuilderImpl<T>(mainQuery, queryContext, false, resultType, newListener, finalSetOperationBuilder);
        newListener.onBuilderStarted(next);
        return next;
    }

    protected <Y> StartOngoingSetOperationCriteriaBuilderImpl<T, Y> createStartOngoing(OngoingFinalSetOperationCriteriaBuilderImpl<T, Y> finalSetOperationBuilder, Y endSetResult) {
        finalSetOperationBuilder.setEndSetResult(endSetResult);
        
        BuilderListener<Object> newListener = finalSetOperationBuilder.getSubListener();
        StartOngoingSetOperationCriteriaBuilderImpl<T, Y> next = new StartOngoingSetOperationCriteriaBuilderImpl<T, Y>(mainQuery, queryContext, false, resultType, newListener, finalSetOperationBuilder, endSetResult);
        newListener.onBuilderStarted(next);
        return next;
    }

    protected <Y> OngoingSetOperationCriteriaBuilderImpl<T, Y> createOngoing(OngoingFinalSetOperationCriteriaBuilderImpl<T, Y> finalSetOperationBuilder, Y endSetResult) {
        finalSetOperationBuilder.setEndSetResult(endSetResult);

        BuilderListener<Object> newListener = finalSetOperationBuilder.getSubListener();
        OngoingSetOperationCriteriaBuilderImpl<T, Y> next = new OngoingSetOperationCriteriaBuilderImpl<T, Y>(mainQuery, queryContext, false, resultType, newListener, finalSetOperationBuilder, endSetResult);
        newListener.onBuilderStarted(next);
        return next;
    }

}
