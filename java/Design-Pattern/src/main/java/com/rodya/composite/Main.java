package com.rodya.composite;

public class Main {
    public static void main(String[] args) {
        System.out.println(1+12*(4/2+3)*(6+7) );
        ExpressionParser ep = new ExpressionParser("1+12*(4/2+3)*(6+7)");
        Expression pase = ep.parse();
        System.out.println(pase.getValue());
    }
}
