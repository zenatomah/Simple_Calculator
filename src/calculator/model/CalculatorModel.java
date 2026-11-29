package calculator.model;

import calculator.observer.Observer;
import calculator.observer.Subject;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;


public class CalculatorModel implements Subject {

  

    private static CalculatorModel instance;

    private CalculatorModel() {
    }


    public static CalculatorModel getInstance() {
        if (instance == null) {
            instance = new CalculatorModel();
        }
        return instance;
    }

  

    private static final int MAX_DIGITS = 15;
    public static final String DIVIDE_BY_ZERO_MESSAGE = "Cannot divide by zero";
    public static final String COMPARE_SYMBOL = "==";

    private final List<String> tokens = new ArrayList<>();
    private String resultText = "";
    private String errorMessage = "";
    private boolean showingResult = false;

   

    private final List<Observer> observers = new ArrayList<>();

    @Override
    public void registerObserver(Observer o) {
        if (o != null && !observers.contains(o)) {
            observers.add(o);
        }
    }

    @Override
    public void removeObserver(Observer o) {
        observers.remove(o);
    }

    @Override
    public void notifyObservers() {
        for (Observer o : observers) {
            o.update();
        }
    }

    //  Actions (called by the Controller) 

    
    public void appendDigit(char digit) {
        if (showingResult) {
            resetState();
        }
        errorMessage = "";
        if (lastTokenIsNumber()) {
            String number = lastToken();
            if (countDigits(number) >= MAX_DIGITS) {
                
            } else if (number.equals("0")) {
                setLastToken(String.valueOf(digit));
            } else {
                setLastToken(number + digit);
            }
        } else {
            tokens.add(String.valueOf(digit));
        }
        notifyObservers();
    }

   
    public void appendDecimalPoint() {
        if (showingResult) {
            resetState();
        }
        errorMessage = "";
        if (lastTokenIsNumber()) {
            if (!lastToken().contains(".")) {
                setLastToken(lastToken() + ".");
            }
        } else {
            tokens.add("0.");
        }
        notifyObservers();
    }

    
    public void appendOperator(Operator op) {
        if (showingResult || tokens.isEmpty() || lastTokenIsCompare()) {
            return;
        }
        if (lastTokenIsOperator()) {
            setLastToken(op.getSymbol());
        } else if (wouldDivideByZero()) {
            errorMessage = DIVIDE_BY_ZERO_MESSAGE;
        } else {
            tokens.add(op.getSymbol());
        }
        notifyObservers();
    }

   
    public void appendComparison() {
        if (showingResult || tokens.isEmpty() || hasComparison() || lastTokenIsOperator()) {
            return;
        }
        if (wouldDivideByZero()) {
            errorMessage = DIVIDE_BY_ZERO_MESSAGE;
        } else {
            tokens.add(COMPARE_SYMBOL);
        }
        notifyObservers();
    }

   
    public void calculate() {
        if (showingResult || tokens.isEmpty()
                || lastTokenIsOperator() || lastTokenIsCompare()) {
            return;
        }
        if (wouldDivideByZero()) {
            errorMessage = DIVIDE_BY_ZERO_MESSAGE;
            notifyObservers();
            return;
        }
        if (hasComparison()) {
            int split = tokens.indexOf(COMPARE_SYMBOL);
            Expression left = buildExpression(0, split);
            Expression right = buildExpression(split + 1, tokens.size());
            resultText = String.valueOf(left.equals(right));
        } else {
            Expression expression = buildExpression(0, tokens.size());
            resultText = format(expression.evaluate());
        }
        showingResult = true;
        notifyObservers();
    }

   
    public void clear() {
        resetState();
        notifyObservers();
    }


    public void backspace() {
        if (showingResult || tokens.isEmpty()) {
            return;
        }
        errorMessage = "";
        if (lastTokenIsOperator() || lastTokenIsCompare()) {
            tokens.remove(tokens.size() - 1);
        } else {
            String number = lastToken();
            String shorter = number.substring(0, number.length() - 1);
            if (shorter.isEmpty()) {
                tokens.remove(tokens.size() - 1);
            } else {
                setLastToken(shorter);
            }
        }
        notifyObservers();
    }

  

    /** @return the top line, e.g. "2 + 3 * 4", "2 + 3 * 4 =", or "2 + 3 == 5" */
    public String getExpressionText() {
        String text = String.join(" ", tokens);
        if (showingResult && !hasComparison()) {
            return text + " =";
        }
        return text;
    }

    /** @return the bottom line: the error message, the result ("true"/"false" for ==), or "" */
    public String getResultText() {
        if (hasError()) {
            return errorMessage;
        }
        return showingResult ? resultText : "";
    }

    /** @return true if an error message is shown */
    public boolean hasError() {
        return !errorMessage.isEmpty();
    }

    // ===================== Private helpers =====================

    private void resetState() {
        tokens.clear();
        resultText = "";
        errorMessage = "";
        showingResult = false;
    }

    private String lastToken() {
        return tokens.get(tokens.size() - 1);
    }

    private void setLastToken(String value) {
        tokens.set(tokens.size() - 1, value);
    }

    private boolean hasComparison() {
        return tokens.contains(COMPARE_SYMBOL);
    }

    private boolean lastTokenIsCompare() {
        return !tokens.isEmpty() && lastToken().equals(COMPARE_SYMBOL);
    }

    private boolean lastTokenIsOperator() {
        return !tokens.isEmpty() && isOperator(lastToken());
    }

    private boolean lastTokenIsNumber() {
        return !tokens.isEmpty() && !isOperator(lastToken()) && !lastTokenIsCompare();
    }

    private static boolean isOperator(String token) {
        for (Operator op : Operator.values()) {
            if (op.getSymbol().equals(token)) {
                return true;
            }
        }
        return false;
    }

    private static int countDigits(String number) {
        return number.replace(".", "").length();
    }

    /** @return true if the last number is zero and comes right after "/" */
    private boolean wouldDivideByZero() {
        if (tokens.size() < 2 || !lastTokenIsNumber()) {
            return false;
        }
        String operator = tokens.get(tokens.size() - 2);
        BigDecimal number = new BigDecimal(lastToken());
        return operator.equals(Operator.DIVIDE.getSymbol())
            && number.compareTo(BigDecimal.ZERO) == 0;
    }

    /**
     * Turns part of the tokens into an Expression.
     * @param from index of the first token to use
     * @param to   index just after the last token to use; requires: tokens[to - 1] is a number
     */
    private Expression buildExpression(int from, int to) {
        List<BigDecimal> numbers = new ArrayList<>();
        List<Operator> ops = new ArrayList<>();
        for (String token : tokens.subList(from, to)) {
            if (isOperator(token)) {
                ops.add(Operator.fromSymbol(token));
            } else {
                numbers.add(new BigDecimal(token));
            }
        }
        return new Expression(numbers, ops);
    }

    /** @return the number as plain text, e.g. "10" (never "1E+1") */
    private static String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}