package com.rodya.composite;

public class SubtractExpression extends OperatorExpression {
    public SubtractExpression(Expression left, Expression right) {
        super(left, right);
    }
    @Override
    public int getValue() {
        return left.getValue() - right.getValue();
    }
}
