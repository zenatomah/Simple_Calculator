package calculator.model; // This file belongs to the "model" package

import java.math.BigDecimal;   // exact decimal numbers
import java.math.RoundingMode; // how to round the final result
import java.util.ArrayList;    // a resizable list we can build step by step
import java.util.List;         // the general "list" type

/**
 * An IMMUTABLE arithmetic expression such as 2 + 3 * 4.
 * Once created, it can never change.
 * Its value uses standard precedence: * and / first, then + and -, each from left to right.
 * Two expressions are equal when they have the same VALUE, so 2 + 3 equals 5
 * (like Duration(1, 2) equals Duration(0, 62) in the Equality lecture).
 */
public final class Expression { // "final": no other class may extend it and add changeable fields

    private final List<BigDecimal> operands; // the numbers, in order, e.g. [2, 3, 4]
    private final List<Operator> operators;  // the operators between them, e.g. [ADD, MULTIPLY]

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
        if (operands == null || operators == null) {                       // was a list missing?
            // refuse to create the object
            throw new IllegalArgumentException("Lists must not be null");
        }
        // wrong shape, e.g. "2 +"?
        if (operands.isEmpty() || operands.size() != operators.size() + 1) {
            // refuse
            throw new IllegalArgumentException("Need exactly one more number than operators");
        }
        for (BigDecimal number : operands) {             // look at every number we were given
            if (number == null) {                        // a missing number?
                throw new IllegalArgumentException("Numbers must not be null"); // refuse
            }
        }
        for (int i = 0; i < operators.size(); i++) {     // look at every operator by its position i
            Operator op = operators.get(i);              // the operator at position i
            if (op == null) {                            // a missing operator?
                throw new IllegalArgumentException("Operators must not be null"); // refuse
            }
            // is the number after it zero? (compareTo: 0.0 counts as 0)
            boolean nextIsZero = operands.get(i + 1).compareTo(BigDecimal.ZERO) == 0;
            if (op == Operator.DIVIDE && nextIsZero) {   // dividing by zero?
                throw new IllegalArgumentException("Cannot divide by zero"); // refuse
            }
        }
        // defensive copy: unmodifiable, not shared with anyone
        this.operands = List.copyOf(operands);
        // defensive copy: later changes to the caller's list cannot reach us
        this.operators = List.copyOf(operators);
        checkRep();                              // double-check that the RI holds
    }

    /** Checks the rep invariant. The checks run only when Java is started with -ea. */
    private void checkRep() {
        assert operands != null && operators != null;           // RI line 1
        assert operands.size() >= 1;                            // RI line 2
        assert operands.size() == operators.size() + 1;         // RI line 3
        for (BigDecimal number : operands) {                    // for every number...
            assert number != null;                              // RI line 4 (numbers)
        }
        for (int i = 0; i < operators.size(); i++) {            // for every operator...
            assert operators.get(i) != null;                    // RI line 4 (operators)
            if (operators.get(i) == Operator.DIVIDE) {          // if it is a division...
                // RI line 5: the divisor is not zero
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
        List<BigDecimal> terms = new ArrayList<>();   // temporary list, lives only inside this method
        List<Operator> addOps = new ArrayList<>();    // the + and - operators found between the terms
        BigDecimal current = operands.get(0);         // start with the first number
        for (int i = 0; i < operators.size(); i++) {  // walk through the operators from left to right
            Operator op = operators.get(i);           // the operator at position i
            BigDecimal next = operands.get(i + 1);    // the number that comes after it
            if (op.getPrecedence() == 2) {            // is it * or / ?
                current = op.apply(current, next);    // yes: calculate it right now
            } else {                                  // it is + or -
                terms.add(current);                   // the current term is finished: save it
                addOps.add(op);                       // remember the + or - for pass 2
                current = next;                       // start a new term with the next number
            }
        }
        terms.add(current);                           // save the last term

        // Pass 2: do every + and - from left to right.
        BigDecimal result = terms.get(0);             // start with the first term
        for (int i = 0; i < addOps.size(); i++) {     // walk through the + and - operators
            result = addOps.get(i).apply(result, terms.get(i + 1)); // apply it to the running result
        }
        checkRep();                                   // evaluating must not break the RI
        return result.setScale(10, RoundingMode.HALF_UP) // round to 10 decimal places
                     .stripTrailingZeros();              // and remove useless zeros (3.0000000000 -> 3)
    }

    /** @return the value as plain text, e.g. "14" (equal expressions give the same text) */
    @Override
    public String toString() {
        return evaluate().toPlainString(); // the abstract value is a number, so show the number
    }

    /**
     * Two expressions are equal when they have the same VALUE (the AF gives the same number).
     * So 2 + 3 equals 5, and 10 / 4 equals 2.5, but 2 + 3 does NOT equal 6.
     */
    @Override
    public boolean equals(Object that) {             // the parameter MUST be Object, not Expression
        if (!(that instanceof Expression)) {         // not an Expression at all (or null)?
            return false;                            // then it cannot be equal
        }
        Expression other = (Expression) that;        // it is an Expression: treat it as one
        // compareTo compares the numbers only: 2.5 and 2.50 count as the same value
        return this.evaluate().compareTo(other.evaluate()) == 0;
    }

    /** Equal expressions always return the same hash code (required by the Object contract). */
    @Override
    public int hashCode() {
        // evaluate() already removes trailing zeros, so equal values give the same BigDecimal
        return evaluate().hashCode();
    }
}