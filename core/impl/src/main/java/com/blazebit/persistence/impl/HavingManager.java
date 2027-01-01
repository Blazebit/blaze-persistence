/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.impl;

import java.util.Set;

import com.blazebit.persistence.impl.builder.predicate.HavingOrBuilderImpl;
import com.blazebit.persistence.parser.SimpleQueryGenerator;
import com.blazebit.persistence.parser.expression.Expression;
import com.blazebit.persistence.parser.expression.ExpressionFactory;

/**
 *
 * @author Moritz Becker
 * @since 1.0.0
 */
public class HavingManager extends PredicateManager<HavingManager> {

    private final GroupByExpressionGatheringVisitor groupByExpressionGatheringVisitor;

    HavingManager(ResolvingQueryGenerator queryGenerator, ParameterManager parameterManager, SubqueryInitiatorFactory subqueryInitFactory, ExpressionFactory expressionFactory, GroupByExpressionGatheringVisitor groupByExpressionGatheringVisitor) {
        super(queryGenerator, parameterManager, subqueryInitFactory, expressionFactory);
        this.groupByExpressionGatheringVisitor = groupByExpressionGatheringVisitor;
    }

    @Override
    protected String getClauseName() {
        return "HAVING";
    }

    @Override
    public ClauseType getClauseType() {
        return ClauseType.HAVING;
    }

    <X> HavingOrBuilderImpl<X> havingOr(X builder) {
        return rootPredicate.startBuilder(new HavingOrBuilderImpl<X>(builder, rootPredicate, subqueryInitFactory, expressionFactory, parameterManager));
    }

    void buildImplicitGroupByClauses(GroupByManager groupByManager, boolean hasGroupBy, JoinVisitor joinVisitor) {
        if (rootPredicate.getPredicate().getChildren().isEmpty()) {
            return;
        }

        StringBuilder sb = new StringBuilder();
        queryGenerator.setQueryBuffer(sb);
        queryGenerator.setClauseType(ClauseType.GROUP_BY);
        SimpleQueryGenerator.BooleanLiteralRenderingContext oldBooleanLiteralRenderingContext = queryGenerator.setBooleanLiteralRenderingContext(SimpleQueryGenerator.BooleanLiteralRenderingContext.PREDICATE);

        Set<Expression> extractedGroupByExpressions = groupByExpressionGatheringVisitor.extractGroupByExpressions(rootPredicate.getPredicate(), getClauseType());
        if (!extractedGroupByExpressions.isEmpty()) {
            for (Expression expr : extractedGroupByExpressions) {
                queryGenerator.generate(expr);
                groupByManager.collect(new ResolvedExpression(sb.toString(), expr), ClauseType.HAVING, hasGroupBy, joinVisitor);
                sb.setLength(0);
            }
        }
        
        queryGenerator.setBooleanLiteralRenderingContext(oldBooleanLiteralRenderingContext);
        queryGenerator.setClauseType(null);
        groupByExpressionGatheringVisitor.clear();
    }

    public boolean isEmpty() {
        return rootPredicate.getPredicate().getChildren().isEmpty();
    }
}
