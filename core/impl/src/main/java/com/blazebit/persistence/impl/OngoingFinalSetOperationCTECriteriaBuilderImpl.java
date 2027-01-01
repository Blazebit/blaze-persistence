/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.impl;

import com.blazebit.persistence.OngoingFinalSetOperationCTECriteriaBuilder;
import com.blazebit.persistence.parser.expression.ExpressionCopyContext;
import com.blazebit.persistence.spi.SetOperationType;

import java.util.Map;

/**
 *
 * @param <T> The query result type
 * @param <EndSetResult> The continuation returned by endSet()
 * @author Christian Beikov
 * @since 1.1.0
 */
public class OngoingFinalSetOperationCTECriteriaBuilderImpl<T, EndSetResult> extends BaseFinalSetOperationCTECriteriaBuilderImpl<T, EndSetResult, OngoingFinalSetOperationCTECriteriaBuilder<EndSetResult>> implements OngoingFinalSetOperationCTECriteriaBuilder<EndSetResult>, CTEInfoBuilder {

    public OngoingFinalSetOperationCTECriteriaBuilderImpl(MainQuery mainQuery, QueryContext queryContext, Class<Object> clazz, T result, SetOperationType operator, boolean nested, CTEBuilderListener listener, FullSelectCTECriteriaBuilderImpl<?> initiator) {
        super(mainQuery, queryContext, clazz, result, operator, nested, listener, initiator, null);
    }

    public OngoingFinalSetOperationCTECriteriaBuilderImpl(BaseFinalSetOperationBuilderImpl<Object, EndSetResult, OngoingFinalSetOperationCTECriteriaBuilder<EndSetResult>> builder, MainQuery mainQuery, QueryContext queryContext, Map<JoinManager, JoinManager> joinManagerMapping, ExpressionCopyContext copyContext) {
        super(builder, mainQuery, queryContext, joinManagerMapping, copyContext);
    }

    @Override
    AbstractCommonQueryBuilder<Object, OngoingFinalSetOperationCTECriteriaBuilder<EndSetResult>, AbstractCommonQueryBuilder<?, ?, ?, ?, ?>, AbstractCommonQueryBuilder<?, ?, ?, ?, ?>, BaseFinalSetOperationBuilderImpl<Object, EndSetResult, OngoingFinalSetOperationCTECriteriaBuilder<EndSetResult>>> copy(QueryContext queryContext, Map<JoinManager, JoinManager> joinManagerMapping, ExpressionCopyContext copyContext) {
        return new OngoingFinalSetOperationCTECriteriaBuilderImpl<>(this, queryContext.getParent().mainQuery, queryContext, joinManagerMapping, copyContext);
    }
}
