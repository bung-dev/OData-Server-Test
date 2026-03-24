package com.example.odata.filter;

import com.example.odata.entity.Product;
import jakarta.persistence.criteria.*;
import org.apache.olingo.server.api.ODataApplicationException;
import org.apache.olingo.server.api.uri.queryoption.expression.BinaryOperatorKind;
import org.apache.olingo.server.api.uri.queryoption.expression.ExpressionVisitException;
import org.apache.olingo.server.api.uri.queryoption.expression.MethodKind;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FilterExpressionVisitorTest {

    @Mock Root<Product> root;
    @Mock CriteriaBuilder cb;
    @Mock Predicate predicate;

    @SuppressWarnings("rawtypes")
    @Mock Path pricePath;
    @SuppressWarnings("rawtypes")
    @Mock Path ratingPath;
    @SuppressWarnings("rawtypes")
    @Mock Expression nameExpr;

    private FilterExpressionVisitor visitor;

    @BeforeEach
    void setUp() {
        visitor = new FilterExpressionVisitor(root, cb);
    }

    @Test
    @SuppressWarnings("unchecked")
    void visitBinaryOperator_GT_Predicate생성() throws ExpressionVisitException, ODataApplicationException {
        when(pricePath.getJavaType()).thenReturn((Class) Integer.class);
        when(cb.greaterThan(any(Expression.class), any(Comparable.class))).thenReturn(predicate);

        Object result = visitor.visitBinaryOperator(BinaryOperatorKind.GT, pricePath, 100);

        assertThat(result).isEqualTo(predicate);
        verify(cb).greaterThan(any(Expression.class), eq(100));
    }

    @Test
    @SuppressWarnings("unchecked")
    void visitBinaryOperator_LE_Predicate생성() throws ExpressionVisitException, ODataApplicationException {
        when(ratingPath.getJavaType()).thenReturn((Class) Double.class);
        when(cb.lessThanOrEqualTo(any(Expression.class), any(Comparable.class))).thenReturn(predicate);

        Object result = visitor.visitBinaryOperator(BinaryOperatorKind.LE, ratingPath, 3.0);

        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @SuppressWarnings("unchecked")
    void visitBinaryOperator_AND_AndPredicate생성() throws ExpressionVisitException, ODataApplicationException {
        Predicate left = mock(Predicate.class);
        Predicate right = mock(Predicate.class);
        when(cb.and(left, right)).thenReturn(predicate);

        Object result = visitor.visitBinaryOperator(BinaryOperatorKind.AND, left, right);

        assertThat(result).isEqualTo(predicate);
        verify(cb).and(left, right);
    }

    @Test
    @SuppressWarnings("unchecked")
    void visitBinaryOperator_OR_OrPredicate생성() throws ExpressionVisitException, ODataApplicationException {
        Predicate left = mock(Predicate.class);
        Predicate right = mock(Predicate.class);
        when(cb.or(left, right)).thenReturn(predicate);

        Object result = visitor.visitBinaryOperator(BinaryOperatorKind.OR, left, right);

        assertThat(result).isEqualTo(predicate);
        verify(cb).or(left, right);
    }

    @Test
    @SuppressWarnings("unchecked")
    void visitMethodCall_CONTAINS_LikePredicate생성() throws ExpressionVisitException, ODataApplicationException {
        Expression<String> lowerExpr = mock(Expression.class);
        when(cb.lower(any(Expression.class))).thenReturn(lowerExpr);
        when(cb.like(any(Expression.class), anyString())).thenReturn(predicate);

        List<Object> params = Arrays.asList(nameExpr, "노트");
        Object result = visitor.visitMethodCall(MethodKind.CONTAINS, params);

        assertThat(result).isEqualTo(predicate);
        verify(cb).like(lowerExpr, "%노트%");
    }

    @Test
    @SuppressWarnings("unchecked")
    void visitMethodCall_STARTSWITH_LikePredicate생성() throws ExpressionVisitException, ODataApplicationException {
        Expression<String> lowerExpr = mock(Expression.class);
        when(cb.lower(any(Expression.class))).thenReturn(lowerExpr);
        when(cb.like(any(Expression.class), anyString())).thenReturn(predicate);

        List<Object> params = Arrays.asList(nameExpr, "갤");
        Object result = visitor.visitMethodCall(MethodKind.STARTSWITH, params);

        assertThat(result).isEqualTo(predicate);
        verify(cb).like(lowerExpr, "갤%");
    }

    @Test
    @SuppressWarnings("unchecked")
    void visitBinaryOperator_AND_listOverload() throws ExpressionVisitException, ODataApplicationException {
        Predicate left = mock(Predicate.class);
        Predicate right = mock(Predicate.class);
        when(cb.and(left, right)).thenReturn(predicate);

        Object result = visitor.visitBinaryOperator(BinaryOperatorKind.AND, left, List.of(right));

        assertThat(result).isEqualTo(predicate);
    }
}
