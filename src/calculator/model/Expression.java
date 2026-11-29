package calculator.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * An IMMUTABLE arithmetic expression such as 2 + 3 * 4.
 * Once created, it can never change.
 * Its value uses standard precedence: * and / first, then + and -, each from left to right.
 * Two expressions are equal when they have the same VALUE, so 2 + 3 equals 5.
 */
public final class Expression {

    private final List<BigDecimal> operands;
    private final List<Operator> operators;

    // Rep invariant (RI):
    //   operands != null and operators != null
    //   operands.size() >= 1
    //   operands.size() == operators.size() + 1
    //   no element of operands or operators is null
    //   for every index i, if operators.get(i) == DIVIDE then
    //       operands.get(i + 1).compareTo(BigDecimal.ZERO) != 0
    //
    // Abstraction function (AF):
    //   AF(operands, operators) = the number that is the value of the arithmetic expression
    //       operands[0] operators[0] operands[1] ... operators[n-1] operands[n]
    //   where n = operators.size(), found by applying every MULTIPLY and DIVIDE
    //   from left to right, then every ADD and SUBTRACT from left to right,
    //   rounded to 10 decimal places.
    //   Example: ([2, 3, 4], [ADD, MULTIPLY]) represents the number 14,
    //   and ([14], []) represents the same number 14.
    //
    // Safety from rep exposure:
    //   Both fields are private and final.
    //   The constructor stores unmodifiable copies (List.copyOf) of its inputs,
    //   so the caller's lists are never shared with this object (defensive copying).
    //   No method returns either list; the observers return only immutable values
    //   (a BigDecimal or a String).
    //   The class is final, so no subclass can add mutable state.

    /**
     * Creates an expression.
     * @param operands  the numbers, in order; at least one
     * @param operators the operators between the numbers; exactly operands.size() - 1 of them
     * @throws IllegalArgumentException if an input is null, the sizes do not match,
     *         or a number that comes right after DIVIDE is zero
     */
    public Expression(List<BigDecimal> operands, List<Operator> operators) {
        if (operands == null || operators == null) {
            throw new IllegalArgumentException("Lists must not be null");
        }
        if (operands.isEmpty() || operands.size() != operators.size() + 1) {
            throw new IllegalArgumentException("Need exactly one more number than operators");
        }
        for (BigDecimal number : operands) {
            if (number == null) {
                throw new IllegalArgumentException("Numbers must not be null");
            }
        }
        for (int i = 0; i < operators.size(); i++) {
            Operator op = operators.get(i);
            if (op == null) {
                throw new IllegalArgumentException("Operators must not be null");
            }
            boolean nextIsZero = operands.get(i + 1).compareTo(BigDecimal.ZERO) == 0;
            if (op == Operator.DIVIDE && nextIsZero) {
                throw new IllegalArgumentException("Cannot divide by zero");
            }
        }
        this.operands = List.copyOf(operands);
        this.operators = List.copyOf(operators);
        checkRep();
    }

    /** Checks the rep invariant. The checks run only when Java is started with -ea. */
    private void checkRep() {
        assert operands != null && operators != null;
        assert operands.size() >= 1;
        assert operands.size() == operators.size() + 1;
        for (BigDecimal number : operands) {
            assert number != null;
        }
        for (int i = 0; i < operators.size(); i++) {
            assert operators.get(i) != null;
            if (operators.get(i) == Operator.DIVIDE) {
                assert operands.get(i + 1).compareTo(BigDecimal.ZERO) != 0;
            }
        }
    }

    /**
     * Computes the value of this expression with operator precedence.
     * @return the value, rounded to at most 10 decimal places, without trailing zeros
     */
    public BigDecimal evaluate() {
        // Pass 1: do every * and / from left to right; collect the results ("terms").
        List<BigDecimal> terms = new ArrayList<>();
        List<Operator> addOps = new ArrayList<>();
        BigDecimal current = operands.get(0);
        for (int i = 0; i < operators.size(); i++) {
            Operator op = operators.get(i);
            BigDecimal next = operands.get(i + 1);
            if (op.getPrecedence() == 2) {
                current = op.apply(current, next);
            } else {
                terms.add(current);
                addOps.add(op);
                current = next;
            }
        }
        terms.add(current);

        // Pass 2: do every + and - from left to right.
        BigDecimal result = terms.get(0);
        for (int i = 0; i < addOps.size(); i++) {
            result = addOps.get(i).apply(result, terms.get(i + 1));
        }
        checkRep();
        return result.setScale(10, RoundingMode.HALF_UP)
                     .stripTrailingZeros();
    }

    /** @return the value as plain text, e.g. "14" (equal expressions give the same text) */
    @Override
    public String toString() {
        return evaluate().toPlainString();
    }

    /**
     * Two expressions are equal when they have the same VALUE (the AF gives the same number).
     * So 2 + 3 equals 5, and 10 / 4 equals 2.5, but 2 + 3 does NOT equal 6.
     */
    @Override
    public boolean equals(Object that) {
        if (!(that instanceof Expression)) {
            return false;
        }
        Expression other = (Expression) that;
        return this.evaluate().compareTo(other.evaluate()) == 0;
    }

    /** Equal expressions always return the same hash code (required by the Object contract). */
    @Override
    public int hashCode() {
        return evaluate().hashCode();
    }
}