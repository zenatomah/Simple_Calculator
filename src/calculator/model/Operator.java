package calculator.model;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * The four arithmetic operators of the calculator.
 * An enum is a type with a FIXED list of values, so it is immutable by nature.
 */
public enum Operator {
    ADD("+", 1),
    SUBTRACT("-", 1),
    MULTIPLY("*", 2),
    DIVIDE("/", 2);

    private final String symbol;
    private final int precedence;

    Operator(String symbol, int precedence) {
        this.symbol = symbol;
        this.precedence = precedence;
    }

    /** @return the symbol of this operator, for example "+" */
    public String getSymbol() {
        return symbol;
    }

    /** @return 2 for * and /, 1 for + and - */
    public int getPrecedence() {
        return precedence;
    }

    /**
     * Applies this operator to two numbers.
     * @param left  the number on the left of the operator
     * @param right the number on the right; must not be zero when this is DIVIDE
     * @return the result of: left (operator) right
     */
    public BigDecimal apply(BigDecimal left, BigDecimal right) {
        switch (this) {
            case ADD:      return left.add(right);
            case SUBTRACT: return left.subtract(right);
            case MULTIPLY: return left.multiply(right);
            case DIVIDE:   return left.divide(right, MathContext.DECIMAL128);
            default:       throw new AssertionError("Unknown operator: " + this);
        }
    }

    /**
     * Finds the operator that has the given symbol.
     * @param symbol one of "+", "-", "*", "/"
     * @return the matching operator
     * @throws IllegalArgumentException if no operator has this symbol
     */
    public static Operator fromSymbol(String symbol) {
        for (Operator op : values()) {
            if (op.symbol.equals(symbol)) {
                return op;
            }
        }
        throw new IllegalArgumentException("Unknown operator: " + symbol);
    }
}