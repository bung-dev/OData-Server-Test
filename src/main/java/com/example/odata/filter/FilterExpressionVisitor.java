package com.example.odata.filter;

import com.example.odata.entity.Product;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.apache.olingo.commons.api.edm.EdmEnumType;
import org.apache.olingo.commons.api.edm.EdmType;
import org.apache.olingo.commons.api.http.HttpStatusCode;
import org.apache.olingo.server.api.uri.queryoption.expression.BinaryOperatorKind;
import org.apache.olingo.server.api.uri.queryoption.expression.MethodKind;
import org.apache.olingo.server.api.uri.queryoption.expression.UnaryOperatorKind;
import org.apache.olingo.server.api.ODataApplicationException;
import org.apache.olingo.server.api.uri.UriResource;
import org.apache.olingo.server.api.uri.UriResourceProperty;
import org.apache.olingo.server.api.uri.queryoption.expression.ExpressionVisitException;
import org.apache.olingo.server.api.uri.queryoption.expression.ExpressionVisitor;
import org.apache.olingo.server.api.uri.queryoption.expression.Literal;
import org.apache.olingo.server.api.uri.queryoption.expression.Member;

import java.util.List;
import java.util.Locale;

public class FilterExpressionVisitor implements ExpressionVisitor<Object> {

    private final Root<Product> root;
    private final CriteriaBuilder cb;

    public FilterExpressionVisitor(Root<Product> root, CriteriaBuilder cb) {
        this.root = root;
        this.cb = cb;
    }

    @Override
    public Object visitBinaryOperator(BinaryOperatorKind operator, Object left, List<Object> right)
            throws ExpressionVisitException, ODataApplicationException {
        Object rightVal = right.get(0);

        if (operator == BinaryOperatorKind.AND) {
            return cb.and((Predicate) left, (Predicate) rightVal);
        }
        if (operator == BinaryOperatorKind.OR) {
            return cb.or((Predicate) left, (Predicate) rightVal);
        }

        if (!(left instanceof Expression)) {
            throw new ODataApplicationException("Left side of comparison must be a property",
                    HttpStatusCode.BAD_REQUEST.getStatusCode(), Locale.ENGLISH);
        }

        // Type coercion: align literal numeric type to JPA field type
        if (left instanceof jakarta.persistence.criteria.Path && rightVal instanceof Number) {
            rightVal = coerceNumber((jakarta.persistence.criteria.Path<?>) left, (Number) rightVal);
        }

        @SuppressWarnings("unchecked")
        Expression<Comparable> leftExpr = (Expression<Comparable>) left;
        @SuppressWarnings("unchecked")
        Comparable rightComp = (Comparable) rightVal;

        switch (operator) {
            case EQ:
                return rightVal == null ? cb.isNull(leftExpr) : cb.equal(leftExpr, rightVal);
            case NE:
                return rightVal == null ? cb.isNotNull(leftExpr) : cb.notEqual(leftExpr, rightVal);
            case GT:
                return cb.greaterThan(leftExpr, rightComp);
            case LT:
                return cb.lessThan(leftExpr, rightComp);
            case GE:
                return cb.greaterThanOrEqualTo(leftExpr, rightComp);
            case LE:
                return cb.lessThanOrEqualTo(leftExpr, rightComp);
            default:
                throw new ODataApplicationException("Unsupported binary operator: " + operator,
                        HttpStatusCode.NOT_IMPLEMENTED.getStatusCode(), Locale.ENGLISH);
        }
    }

    @Override
    public Object visitBinaryOperator(BinaryOperatorKind operator, Object left, Object right)
            throws ExpressionVisitException, ODataApplicationException {
        return visitBinaryOperator(operator, left, java.util.Collections.singletonList(right));
    }

    @Override
    public Object visitUnaryOperator(UnaryOperatorKind operator, Object operand)
            throws ExpressionVisitException, ODataApplicationException {
        if (operator == UnaryOperatorKind.NOT && operand instanceof Predicate) {
            return cb.not((Predicate) operand);
        }
        throw new ODataApplicationException("Unsupported unary operator: " + operator,
                HttpStatusCode.NOT_IMPLEMENTED.getStatusCode(), Locale.ENGLISH);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object visitMethodCall(MethodKind methodCall, List<Object> parameters)
            throws ExpressionVisitException, ODataApplicationException {
        if (parameters.size() < 2) {
            throw new ODataApplicationException("String function requires 2 parameters",
                    HttpStatusCode.BAD_REQUEST.getStatusCode(), Locale.ENGLISH);
        }
        Expression<String> field = (Expression<String>) parameters.get(0);
        String value = String.valueOf(parameters.get(1)).toLowerCase();

        switch (methodCall) {
            case CONTAINS:
                return cb.like(cb.lower(field), "%" + value + "%");
            case STARTSWITH:
                return cb.like(cb.lower(field), value + "%");
            case ENDSWITH:
                return cb.like(cb.lower(field), "%" + value);
            default:
                throw new ODataApplicationException("Unsupported method: " + methodCall,
                        HttpStatusCode.NOT_IMPLEMENTED.getStatusCode(), Locale.ENGLISH);
        }
    }

    @Override
    public Object visitLambdaExpression(String lambdaFunction, String lambdaVariable,
                                        org.apache.olingo.server.api.uri.queryoption.expression.Expression expression)
            throws ExpressionVisitException, ODataApplicationException {
        throw new ODataApplicationException("Lambda expressions are not supported",
                HttpStatusCode.NOT_IMPLEMENTED.getStatusCode(), Locale.ENGLISH);
    }

    @Override
    public Object visitMember(Member member) throws ExpressionVisitException, ODataApplicationException {
        List<UriResource> parts = member.getResourcePath().getUriResourceParts();
        if (parts.isEmpty() || !(parts.get(0) instanceof UriResourceProperty)) {
            throw new ODataApplicationException("Invalid member expression",
                    HttpStatusCode.BAD_REQUEST.getStatusCode(), Locale.ENGLISH);
        }
        String propertyName = ((UriResourceProperty) parts.get(0)).getProperty().getName();
        return root.get(toCamelCase(propertyName));
    }

    @Override
    public Object visitAlias(String aliasName) throws ExpressionVisitException, ODataApplicationException {
        throw new ODataApplicationException("Alias is not supported",
                HttpStatusCode.NOT_IMPLEMENTED.getStatusCode(), Locale.ENGLISH);
    }

    @Override
    public Object visitTypeLiteral(EdmType type) throws ExpressionVisitException, ODataApplicationException {
        throw new ODataApplicationException("Type literals are not supported",
                HttpStatusCode.NOT_IMPLEMENTED.getStatusCode(), Locale.ENGLISH);
    }

    @Override
    public Object visitLambdaReference(String variableName)
            throws ExpressionVisitException, ODataApplicationException {
        throw new ODataApplicationException("Lambda references are not supported",
                HttpStatusCode.NOT_IMPLEMENTED.getStatusCode(), Locale.ENGLISH);
    }

    @Override
    public Object visitEnum(EdmEnumType type, List<String> enumValues)
            throws ExpressionVisitException, ODataApplicationException {
        throw new ODataApplicationException("Enum literals are not supported",
                HttpStatusCode.NOT_IMPLEMENTED.getStatusCode(), Locale.ENGLISH);
    }

    @Override
    public Object visitLiteral(Literal literal) throws ExpressionVisitException, ODataApplicationException {
        String text = literal.getText();
        EdmType type = literal.getType();

        if (type == null || "null".equals(text)) {
            return null;
        }

        String typeName = type.getName();
        try {
            switch (typeName) {
                case "String":
                    return text.startsWith("'") && text.endsWith("'")
                            ? text.substring(1, text.length() - 1)
                            : text;
                case "Int32":
                    return Integer.parseInt(text);
                case "Int64": {
                    String t = (text.endsWith("L") || text.endsWith("l"))
                            ? text.substring(0, text.length() - 1) : text;
                    return Long.parseLong(t);
                }
                case "Double":
                    return Double.parseDouble(text);
                case "Decimal":
                    return new java.math.BigDecimal(text);
                case "Boolean":
                    return Boolean.parseBoolean(text);
                default:
                    return text;
            }
        } catch (NumberFormatException e) {
            throw new ODataApplicationException("Invalid literal value: " + text,
                    HttpStatusCode.BAD_REQUEST.getStatusCode(), Locale.ENGLISH);
        }
    }

    private Object coerceNumber(jakarta.persistence.criteria.Path<?> path, Number value) {
        Class<?> javaType = path.getJavaType();
        if (javaType == Double.class || javaType == double.class) {
            return value.doubleValue();
        } else if (javaType == Integer.class || javaType == int.class) {
            return value.intValue();
        } else if (javaType == Long.class || javaType == long.class) {
            return value.longValue();
        } else if (javaType == Float.class || javaType == float.class) {
            return value.floatValue();
        }
        return value;
    }

    private String toCamelCase(String name) {
        if (name == null || name.isEmpty()) return name;
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }
}
