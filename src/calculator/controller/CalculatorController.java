package calculator.controller;

import calculator.model.CalculatorModel;
import calculator.model.Operator;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;


public class CalculatorController implements ActionListener {

    private final CalculatorModel model;

    /**  (the Singleton) */
    public CalculatorController(CalculatorModel model) {
        this.model = model;
    }

    /** Swing calls this method automatically */
    @Override
    public void actionPerformed(ActionEvent e) {
        handleCommand(e.getActionCommand());
    }

    /**
     * Sends the command to the right model method.
     * @param command the text of the clicked button
     * @throws IllegalArgumentException if the command is unknown
     */
    public void handleCommand(String command) {
        if (command.length() == 1 && Character.isDigit(command.charAt(0))) {
            model.appendDigit(command.charAt(0));
        } else if (command.equals(".")) {
            model.appendDecimalPoint();
        } else if (command.equals(CalculatorModel.COMPARE_SYMBOL)) {
            model.appendComparison();
        } else if (command.equals("=")) {
            model.calculate();
        } else if (command.equals("C")) {
            model.clear();
        } else if (command.equals("DEL")) {
            model.backspace();
        } else {
            model.appendOperator(Operator.fromSymbol(command));
        }
    }
}