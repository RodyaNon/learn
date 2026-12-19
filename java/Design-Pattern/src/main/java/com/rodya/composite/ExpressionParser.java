package com.rodya.composite;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

public class ExpressionParser {
    private final String infix;
    private int index = 0;
    public  ExpressionParser(String infix) {
        this.infix = infix;
    }
    // 中缀转后缀
    private List<String> toSuffix(){
        List<String> result = new ArrayList<>();
        LinkedList<String> stack = new LinkedList<>();

        while (index < infix.length()){
            char c = infix.charAt(index);
            if (c == '('){
                stack.addLast(c+"");
            } else if (c == ')'){
                while (!stack.getLast().equals("(")){
                    result.add(stack.removeLast());
                }
                stack.removeLast();
            } else if (c == '*' || c == '/'){
                while ((!stack.isEmpty()) && (stack.getLast().equals("*") || stack.getLast().equals("/"))){
                    result.add(stack.removeLast());
                }
                stack.addLast(c+"");
            } else if (c == '+' || c == '-'){
                while (toIsOperator(stack)){
                    result.add(stack.removeLast());
                }
                stack.addLast(c+"");
            } else  if (Character.isDigit(c)){
                StringBuilder sb = new StringBuilder();
                while (index < infix.length() && Character.isDigit(infix.charAt(index))){
                    sb.append(infix.charAt(index));
                    index++;
                }
                index--;
                result.add(sb.toString());
            } else if  (c == ' '){
                continue;
            } else {
                throw new IllegalStateException("非法字符！");
            }
            index++;
        }
        while (!stack.isEmpty()){
            result.add(stack.removeLast());
        }
        return result;
    }

    public Expression parse() {
        List<String> suffix = this.toSuffix();
        LinkedList<Expression> stack = new LinkedList<>();
        for (String s : suffix){
            if (s.equals("+")){
                Expression right = stack.removeLast();
                stack.add(new AddExpression(stack.removeLast(), right));
            }  else if (s.equals("-")){
                Expression right = stack.removeLast();
                stack.add(new SubtractExpression(stack.removeLast(), right));
            } else if  (s.equals("*")){
                Expression right = stack.removeLast();
                stack.add(new MultiplyExpression(stack.removeLast(), right));
            } else if  (s.equals("/")){
                Expression right = stack.removeLast();
                stack.add(new DevisionExpression(stack.removeLast(), right));
            } else {
                int value = Integer.parseInt(s);
                stack.addLast(new NumberExpression(value));
            }
        }
        return stack.getLast();
    }


    private  boolean toIsOperator(LinkedList<String> stack){
        if (stack.isEmpty()){
            return false;
        }
        return Set.of("+","-","*","/").contains(stack.getLast());
    }
}
