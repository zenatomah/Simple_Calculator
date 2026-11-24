package calculator.model; // This file belongs to the "model" package

import calculator.observer.Observer; // the interface the window implements
import calculator.observer.Subject;  // the interface this class implements
import java.math.BigDecimal; // exact decimal numbers
import java.util.ArrayList;  // resizable list
import java.util.List;       // general list type

/**
 * The single calculator state (Singleton pattern) and all calculator rules.
 * It is the Subject of the Observer pattern: it tells the window whenever it changes.
 * This class does not know anything about Swing.
 */
public class CalculatorModel implements Subject {

    // ===================== Singleton =====================

    private static CalculatorModel instance; // the one and only object; static = belongs to the class

    private CalculatorModel() {
        // private constructor: no other class can write "new CalculatorModel()"
    }

    /** @return the single CalculatorModel, creating it the first time it is needed */
    public static CalculatorModel getInstance() {
        if (instance == null) {                // has the object been created yet?
            instance = new CalculatorModel();  // no: create it now (lazy instantiation)
        }
        return instance;                       // always return the same object
    }

    // ===================== State =====================

    private static final int MAX_DIGITS = 15; // a number may have at most 15 digits
    public static final String DIVIDE_BY_ZERO_MESSAGE = "Cannot divide by zero"; // error text
    public static final String COMPARE_SYMBOL = "=="; // the comparison button and token

    private final List<String> tokens = new ArrayList<>(); // what was typed, e.g. ["12", "+", "3"]
    private String resultText = "";       // the result shown after "="
    private String errorMessage = "";     // the error shown in red ("" means no error)
    private boolean showingResult = false; // true right after "=" was pressed

    // ===================== Subject (Observer pattern) =====================

    private final List<Observer> observers = new ArrayList<>(); // everyone who wants updates

    @Override
    public void registerObserver(Observer o) {
        // ignore null and avoid adding the same observer twice
        if (o != null && !observers.contains(o)) {
            observers.add(o);                       // add it to the list
        }
    }

    @Override
    public void removeObserver(Observer o) {
        observers.remove(o); // take it out of the list
    }

    @Override
    public void notifyObservers() {
        for (Observer o : observers) { // for every registered observer...
            o.update();                // ...tell it that the state changed
        }
    }

    // ===================== Actions (called by the Controller) =====================

    /**
     * Adds a digit to the current number.
     * @param digit requires '0' to '9'
     */
    public void appendDigit(char digit) {
        if (showingResult) {                             // a result is on the screen?
            resetState();                                // a new digit starts a new expression
        }
        errorMessage = "";                               // typing clears any old error
        if (lastTokenIsNumber()) {                       // are we in the middle of a number?
            String number = lastToken();                 // the number typed so far, e.g. "12"
            if (countDigits(number) >= MAX_DIGITS) {     // already 15 digits?
                // ignore the extra digit
            } else if (number.equals("0")) {             // the number is just "0"?
                setLastToken(String.valueOf(digit));     // replace it: "0" then "7" becomes "7"
            } else {                                     // normal case
                setLastToken(number + digit);            // "12" then "3" becomes "123"
            }
        } else {
            // nothing typed yet, or the last token is an operator or "=="
            tokens.add(String.valueOf(digit));           // start a new number
        }
        notifyObservers();                               // tell the window to redraw
    }

    /** Adds a decimal point to the current number (at most one per number). */
    public void appendDecimalPoint() {
        if (showingResult) {                             // a result is on the screen?
            resetState();                                // start a new expression
        }
        errorMessage = "";                               // clear any old error
        if (lastTokenIsNumber()) {                       // in the middle of a number?
            if (!lastToken().contains(".")) {            // only if it has no point yet
                setLastToken(lastToken() + ".");         // "12" becomes "12."
            }
        } else {                                         // no number yet
            tokens.add("0.");                            // "." alone becomes "0."
        }
        notifyObservers();                               // tell the window to redraw
    }

    /**
     * Adds an operator after the current number.
     * Ignored when nothing is typed, right after "==", or when a result is shown.
     * A second operator in a row replaces the first one.
     */
    public void appendOperator(Operator op) {
        if (showingResult || tokens.isEmpty() || lastTokenIsCompare()) { // nothing to operate on?
            return;                                      // ignore the key
        }
        if (lastTokenIsOperator()) {                     // "5 +" then "*" ?
            setLastToken(op.getSymbol());                // replace: "5 *"
        } else if (wouldDivideByZero()) {                // "5 / 0" then another operator?
            errorMessage = DIVIDE_BY_ZERO_MESSAGE;       // block it and show the error
        } else {                                         // normal case
            tokens.add(op.getSymbol());                  // add the operator
        }
        notifyObservers();                               // tell the window to redraw
    }

    /**
     * The "==" key: ends the left expression and starts the right one.
     * Ignored when nothing complete is typed, when "==" is already there, or a result is shown.
     */
    public void appendComparison() {
        if (showingResult || tokens.isEmpty() || hasComparison() || lastTokenIsOperator()) {
            return;                                      // ignore the key
        }
        if (wouldDivideByZero()) {                       // left side ends with "/ 0"?
            errorMessage = DIVIDE_BY_ZERO_MESSAGE;       // block it and show the error
        } else {
            tokens.add(COMPARE_SYMBOL);                  // "2 + 3" becomes "2 + 3 =="
        }
        notifyObservers();                               // tell the window to redraw
    }

    /**
     * The "=" key.
     * Without "==": builds an Expression and shows its value.
     * With "==": builds two Expressions and shows whether they are equal (true / false).
     */
    public void calculate() {
        if (showingResult || tokens.isEmpty()
                || lastTokenIsOperator() || lastTokenIsCompare()) { // incomplete, e.g. "5 +"?
            return;                                                // ignore the key
        }
        if (wouldDivideByZero()) {                       // ends with "/ 0"?
            errorMessage = DIVIDE_BY_ZERO_MESSAGE;       // show the error instead of a result
            notifyObservers();                           // tell the window to redraw
            return;                                      // stop here
        }
        if (hasComparison()) {                           // comparison mode: "left == right"
            int split = tokens.indexOf(COMPARE_SYMBOL);  // where "==" is in the list
            Expression left = buildExpression(0, split);                 // tokens before "=="
            Expression right = buildExpression(split + 1, tokens.size()); // tokens after "=="
            resultText = String.valueOf(left.equals(right)); // uses Expression.equals(): "true"/"false"
        } else {                                         // normal calculation
            Expression expression = buildExpression(0, tokens.size()); // all the tokens
            resultText = format(expression.evaluate());  // calculate and turn into display text
        }
        showingResult = true;                            // remember that a result is on screen
        notifyObservers();                               // tell the window to redraw
    }

    /** The "C" key: empties everything. */
    public void clear() {
        resetState();       // forget the expression, the result and the error
        notifyObservers();  // tell the window to redraw
    }

    /** The "DEL" key: removes the last character, the last operator, or "==". */
    public void backspace() {
        if (showingResult || tokens.isEmpty()) {         // nothing to delete, or a result is shown?
            return;                                      // ignore the key
        }
        errorMessage = "";                               // clear any old error
        if (lastTokenIsOperator() || lastTokenIsCompare()) { // last thing typed was "+" or "=="?
            tokens.remove(tokens.size() - 1);            // remove the whole token
        } else {                                         // last thing typed was a number
            String number = lastToken();                 // e.g. "123"
            String shorter = number.substring(0, number.length() - 1); // e.g. "12"
            if (shorter.isEmpty()) {                     // the number is now empty?
                tokens.remove(tokens.size() - 1);        // remove it completely
            } else {
                setLastToken(shorter);                   // keep the shorter number
            }
        }
        notifyObservers();                               // tell the window to redraw
    }

    // ===================== Getters (called by the View) =====================

    /** @return the top line, e.g. "2 + 3 * 4", "2 + 3 * 4 =", or "2 + 3 == 5" */
    public String getExpressionText() {
        String text = String.join(" ", tokens);          // join the tokens with spaces
        if (showingResult && !hasComparison()) {         // a normal result is shown?
            return text + " =";                          // add " =" at the end
        }
        return text;                                     // otherwise show the tokens as they are
    }

    /** @return the bottom line: the error message, the result ("true"/"false" for ==), or "" */
    public String getResultText() {
        if (hasError()) {                                // an error is waiting?
            return errorMessage;                         // show the error
        }
        return showingResult ? resultText : "";          // show the result, or nothing
    }

    /** @return true if an error message is shown */
    public boolean hasError() {
        return !errorMessage.isEmpty();                  // any text means there is an error
    }

    // ===================== Private helpers =====================

    private void resetState() {
        tokens.clear();          // forget everything typed
        resultText = "";         // forget the result
        errorMessage = "";       // forget the error
        showingResult = false;   // no result on screen
    }

    private String lastToken() {
        return tokens.get(tokens.size() - 1);            // the last item in the list
    }

    private void setLastToken(String value) {
        tokens.set(tokens.size() - 1, value);            // replace the last item in the list
    }

    private boolean hasComparison() {
        return tokens.contains(COMPARE_SYMBOL);          // was "==" pressed?
    }

    private boolean lastTokenIsCompare() {
        return !tokens.isEmpty() && lastToken().equals(COMPARE_SYMBOL); // last item is "=="?
    }

    private boolean lastTokenIsOperator() {
        return !tokens.isEmpty() && isOperator(lastToken()); // list not empty AND last item is + - * /
    }

    private boolean lastTokenIsNumber() {
        // list not empty AND the last item is neither + - * / nor "=="
        return !tokens.isEmpty() && !isOperator(lastToken()) && !lastTokenIsCompare();
    }

    private static boolean isOperator(String token) {
        for (Operator op : Operator.values()) {          // check all four operators
            if (op.getSymbol().equals(token)) {          // does the token match this symbol?
                return true;                             // yes: it is an operator
            }
        }
        return false;                                    // no match: it is not an operator
    }

    private static int countDigits(String number) {
        return number.replace(".", "").length();         // count characters, ignoring the decimal point
    }

    /** @return true if the last number is zero and comes right after "/" */
    private boolean wouldDivideByZero() {
        if (tokens.size() < 2 || !lastTokenIsNumber()) { // need at least "x / y"
            return false;
        }
        String operator = tokens.get(tokens.size() - 2); // the token before the last number
        BigDecimal number = new BigDecimal(lastToken()); // the last number as a BigDecimal
        return operator.equals(Operator.DIVIDE.getSymbol())       // it is a "/"...
            && number.compareTo(BigDecimal.ZERO) == 0;            // ...and the number is zero
    }

    /**
     * Turns part of the tokens into an Expression.
     * @param from index of the first token to use
     * @param to   index just after the last token to use; requires: tokens[to - 1] is a number
     */
    private Expression buildExpression(int from, int to) {
        List<BigDecimal> numbers = new ArrayList<>();    // the numbers we find
        List<Operator> ops = new ArrayList<>();          // the operators we find
        for (String token : tokens.subList(from, to)) {  // go through the chosen part
            if (isOperator(token)) {                     // an operator?
                ops.add(Operator.fromSymbol(token));     // convert "+" to Operator.ADD and keep it
            } else {                                     // a number
                numbers.add(new BigDecimal(token));      // convert "12.5" to a BigDecimal and keep it
            }
        }
        return new Expression(numbers, ops);             // the Expression copies both lists defensively
    }

    /** @return the number as plain text, e.g. "10" (never "1E+1") */
    private static String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString(); // plain digits, no scientific notation
    }
}