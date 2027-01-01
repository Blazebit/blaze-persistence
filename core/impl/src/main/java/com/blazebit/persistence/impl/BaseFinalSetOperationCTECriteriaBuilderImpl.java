/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.impl;

import java.util.List;
import java.util.Map;

import com.blazebit.persistence.BaseFinalSetOperationBuilder;
import com.blazebit.persistence.BaseOngoingFinalSetOperationBuilder;
import com.blazebit.persistence.parser.expression.ExpressionCopyContext;
import com.blazebit.persistence.spi.SetOperationType;

/**
 *
 * @param <T> The query result type
 * @param <EndSetResult> The continuation returned by endSet()
 * @author Christian Beikov
 * @since 1.1.0
 */
public abstract class BaseFinalSetOperationCTECriteriaBuilderImpl<T, EndSetResult, X extends BaseFinalSetOperationBuilder<EndSetResult, X>> extends BaseFinalSetOperationBuilderImpl<Object, EndSetResult, X> implements BaseOngoingFinalSetOperationBuilder<EndSetResult, X>, CTEInfoBuilder {

    protected final T result;
    protected final CTEBuilderListener listener;
    protected final FullSelectCTECriteriaBuilderImpl<?> initiator;
    protected final CTEBuilderListenerImpl subListener;
    
    public BaseFinalSetOperationCTECriteriaBuilderImpl(MainQuery mainQuery, QueryContext queryContext, Class<Object> clazz, T result, SetOperationType operator, boolean nested, CTEBuilderListener listener, FullSelectCTECriteriaBuilderImpl<?> initiator, EndSetResult endSetResult) {
        super(mainQuery, queryContext, false, clazz, operator, nested, endSetResult);
        this.result = result;
        this.listener = listener;
        this.initiator = initiator;
        this.subListener = new CTEBuilderListenerImpl();
    }

    public BaseFinalSetOperationCTECriteriaBuilderImpl(BaseFinalSetOperationBuilderImpl<Object, EndSetResult, X> builder, MainQuery mainQuery, QueryContext queryContext, Map<JoinManager, JoinManager> joinManagerMapping, ExpressionCopyContext copyContext) {
        super(builder, mainQuery, queryContext, joinManagerMapping, copyContext);
        this.result = null;
        this.listener = null;
        this.initiator = null;
        this.subListener = null;
    }

    public FullSelectCTECriteriaBuilderImpl<?> getInitiator() {
        return initiator;
    }
    
    public T getResult() {
        return result;
    }

    public CTEBuilderListener getListener() {
        return listener;
    }

    public CTEBuilderListenerImpl getSubListener() {
        return subListener;
    }

    @Override
    public CTEInfo createCTEInfo() {
        return createCTEInfo(this, this);
    }
    
    private static CTEInfo createCTEInfo(AbstractCommonQueryBuilder<?, ?, ?, ?, ?> queryBuilder, AbstractCommonQueryBuilder<?, ?, ?, ?, ?> target) {
        if (queryBuilder instanceof BaseFinalSetOperationCTECriteriaBuilderImpl<?, ?, ?>) {
            BaseFinalSetOperationCTECriteriaBuilderImpl<?, ?, ?> setOperationBuilder = (BaseFinalSetOperationCTECriteriaBuilderImpl<?, ?, ?>) queryBuilder;
            
            if (setOperationBuilder.initiator == null) {
                return createCTEInfo(setOperationBuilder.setOperationManager.getStartQueryBuilder(), target);
            } else {
                List<String> attributes = setOperationBuilder.initiator.prepareAndGetAttributes();
                List<String> columns = setOperationBuilder.initiator.prepareAndGetColumnNames();
                CTEInfo info = new CTEInfo(setOperationBuilder.initiator.cteKey.getName(), setOperationBuilder.initiator.cteKey.getOwner(), setOperationBuilder.initiator.inline, setOperationBuilder.initiator.cteType, attributes, columns, false, false, target, null);
                return info;
            }
        } else if (queryBuilder instanceof AbstractCTECriteriaBuilder<?, ?, ?, ?, ?>) {
            AbstractCTECriteriaBuilder<?, ?, ?, ?, ?> cteBuilder = (AbstractCTECriteriaBuilder<?, ?, ?, ?, ?>) queryBuilder;
            List<String> attributes = cteBuilder.prepareAndGetAttributes();
            List<String> columns = cteBuilder.prepareAndGetColumnNames();
            CTEInfo info = new CTEInfo(cteBuilder.cteKey.getName(), cteBuilder.cteKey.getOwner(), cteBuilder.inline, cteBuilder.cteType, attributes, columns, false, false, target, null);
            return info;
        }
        
        throw new IllegalArgumentException("Unsupported query builder type for creating a CTE info: " + queryBuilder);
    }

}
