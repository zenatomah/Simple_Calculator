package calculator.view;

import calculator.model.CalculatorModel;
import calculator.model.Operator;
import calculator.observer.Observer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * The calculator window. It only show data and FORWARDS clicks.
 * It never calculates anything.
 */
public class CalculatorView extends JFrame implements Observer {

    private final CalculatorModel model;
    private final JLabel expressionLabel = new JLabel(" ", SwingConstants.RIGHT);
    private final JLabel resultLabel = new JLabel(" ", SwingConstants.RIGHT);
    private final List<JButton> buttons = new ArrayList<>();
    private final Font resultFont = new Font("SansSerif", Font.BOLD, 30);
    private final Font errorFont = new Font("SansSerif", Font.BOLD, 20);

    public CalculatorView(CalculatorModel model) {
        super("Simple Calculator");
        this.model = model;
        buildLayout();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(340, 460);
        setLocationRelativeTo(null);
        model.registerObserver(this);
        update();
    }

    /** Connects every button to the given listener (the controller). */
    public void addButtonListener(ActionListener listener) {
        for (JButton button : buttons) {
            button.addActionListener(listener);
        }
    }

    /** Called by the model after every change: redraw the two lines. */
    @Override
    public void update() {
        expressionLabel.setText(textOrSpace(model.getExpressionText()));
        resultLabel.setText(textOrSpace(model.getResultText()));
        resultLabel.setForeground(model.hasError() ? Color.RED : Color.BLACK);
        resultLabel.setFont(model.hasError() ? errorFont : resultFont);
    }

    private void buildLayout() {
        expressionLabel.setFont(new Font("SansSerif", Font.PLAIN, 18));
        expressionLabel.setForeground(Color.GRAY);
        JPanel display = new JPanel(new GridLayout(2, 1));
        display.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        display.setBackground(Color.WHITE);
        display.setPreferredSize(new Dimension(340, 110));
        display.add(expressionLabel);
        display.add(resultLabel);

        String[] labels = {
            "C", "DEL", Operator.DIVIDE.getSymbol(), Operator.MULTIPLY.getSymbol(),
            "7", "8", "9", Operator.SUBTRACT.getSymbol(),
            "4", "5", "6", Operator.ADD.getSymbol(),
            "1", "2", "3", "."
        };
        JPanel grid = new JPanel(new GridLayout(4, 4, 6, 6));
        for (String label : labels) {
            grid.add(createButton(label));
        }

        JPanel lastRow = new JPanel(new GridLayout(1, 3, 6, 6));
        lastRow.add(createButton("0"));
        lastRow.add(createButton(CalculatorModel.COMPARE_SYMBOL));
        lastRow.add(createButton("="));

        JPanel keypad = new JPanel(new BorderLayout(6, 6));
        keypad.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        keypad.add(grid, BorderLayout.CENTER);
        keypad.add(lastRow, BorderLayout.SOUTH);

        setLayout(new BorderLayout());
        add(display, BorderLayout.NORTH);
        add(keypad, BorderLayout.CENTER);
    }

    private JButton createButton(String label) {
        JButton button = new JButton(label);
        button.setActionCommand(label);
        button.setFont(new Font("SansSerif", Font.BOLD, 20));
        button.setFocusable(false);
        buttons.add(button);
        return button;
    }

    /** An empty JLabel shrinks to zero height, so we show a space instead of "". */
    private static String textOrSpace(String text) {
        return text.isEmpty() ? " " : text;
    }
}
