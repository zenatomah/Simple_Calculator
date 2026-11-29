package calculator;

import calculator.controller.CalculatorController;
import calculator.model.CalculatorModel;
import calculator.view.CalculatorView;
import javax.swing.SwingUtilities;

/** Starts the program and connects Model, View and Controller. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            CalculatorModel model = CalculatorModel.getInstance();
            CalculatorView view = new CalculatorView(model);
            CalculatorController controller = new CalculatorController();
            view.addButtonListener(controller);
            view.setVisible(true);
        });
    }
}