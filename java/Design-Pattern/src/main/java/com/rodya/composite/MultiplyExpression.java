package com.rodya.composite;

public class MultiplyExpression extends OperatorExpression {
    public MultiplyExpression(Expression left, Expression right) {
        super(left, right);
    }
    @Override
    public int getValue() {
        return left.getValue() * right.getValue();
    }
}
