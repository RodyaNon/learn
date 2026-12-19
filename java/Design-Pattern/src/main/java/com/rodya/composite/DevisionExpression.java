package com.rodya.composite;

public class DevisionExpression extends OperatorExpression {
    public DevisionExpression(Expression left, Expression right) {
        super(left, right);
    }
    @Override
    public int getValue() {
        return left.getValue() / right.getValue();
    }
}
