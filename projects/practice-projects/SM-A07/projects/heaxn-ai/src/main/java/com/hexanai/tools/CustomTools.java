package com.hexanai.tools;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Custom tools that the LLM can call via function-calling.
 * Each method returns a Map representing a JSON-serializable result.
 */
@Component
public class CustomTools {

    /**
     * Calculate a mathematical expression using a simple evaluator.
     * Parameters:
     * - expr: the arithmetic expression (e.g. "2+2*3")
     * Returns: {"input":"2+2*3","result":"8","error":null}
     */
    public Map<String, Object> calculate(String expr) {
        try {
            double result = evaluate(expr);
            return Map.of(
                    "input", expr,
                    "result", Double.toString(result),
                    "error", null
            );
        } catch (Exception e) {
            return Map.of(
                    "input", expr,
                    "result", null,
                    "error", e.getMessage()
            );
        }
    }

    /**
     * A very small expression evaluator supporting +,-,*,/ and parentheses.
     * This is intentionally simple and should not be used to evaluate untrusted input
     * in security-sensitive contexts.
     */
    private double evaluate(String expr) {
        String cleaned = expr.replaceAll("\\s+", "");
        return parseExpression(new ParserState(cleaned));
    }

    private static class ParserState {
        final String s;
        int pos = 0;

        ParserState(String s) { this.s = s; }
        boolean hasNext() { return pos < s.length(); }
        char peek() { return s.charAt(pos); }
        char next() { return s.charAt(pos++); }
    }

    private double parseExpression(ParserState p) {
        double value = parseTerm(p);
        while (p.hasNext()) {
            char op = p.peek();
            if (op == '+' || op == '-') {
                p.next();
                double rhs = parseTerm(p);
                value = (op == '+') ? value + rhs : value - rhs;
            } else break;
        }
        return value;
    }

    private double parseTerm(ParserState p) {
        double value = parseFactor(p);
        while (p.hasNext()) {
            char op = p.peek();
            if (op == '*' || op == '/') {
                p.next();
                double rhs = parseFactor(p);
                value = (op == '*') ? value * rhs : value / rhs;
            } else break;
        }
        return value;
    }

    private double parseFactor(ParserState p) {
        if (!p.hasNext()) throw new IllegalArgumentException("Unexpected end of expression");
        char c = p.peek();
        if (c == '(') {
            p.next();
            double v = parseExpression(p);
            if (!p.hasNext() || p.next() != ')') throw new IllegalArgumentException("Missing closing parenthesis");
            return v;
        }
        // number
        StringBuilder sb = new StringBuilder();
        if (c == '+' || c == '-') sb.append(p.next());
        while (p.hasNext()) {
            char ch = p.peek();
            if ((ch >= '0' && ch <= '9') || ch == '.') sb.append(p.next()); else break;
        }
        if (sb.length() == 0) throw new IllegalArgumentException("Expected number at position " + p.pos);
        return Double.parseDouble(sb.toString());
    }
}
