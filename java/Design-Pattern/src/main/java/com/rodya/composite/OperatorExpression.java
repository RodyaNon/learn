package com.rodya.composite;

public abstract class OperatorExpression implements Expression {
    Expression left;
    Expression right;

    OperatorExpression(Expression left, Expression right) {
        this.left = left;
        this.right = right;
    }
}
