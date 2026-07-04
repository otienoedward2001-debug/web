package calc;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

public class CalculatorGUI extends JFrame {
    
    // UI Elements
    private JTextField txtNum1;
    private JTextField txtNum2;
    private JComboBox<String> comboOp;
    private JButton btnCalculate;
    private JLabel lblResult;

    public CalculatorGUI() {
        // Window configurations
        setTitle("Java Desktop Calculator");
        setSize(350, 250);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new GridLayout(5, 2, 10, 10));

        // Initializing components
        txtNum1 = new JTextField();
        txtNum2 = new JTextField();
        String[] operations = {"+", "-", "*", "/", "%"};
        comboOp = new JComboBox<>(operations);
        btnCalculate = new JButton("Calculate");
        lblResult = new JLabel("Result will appear here", SwingConstants.CENTER);

        // Styling elements
        lblResult.setFont(new Font("Arial", Font.BOLD, 14));
        btnCalculate.setBackground(new Color(0, 123, 255));
        btnCalculate.setForeground(Color.WHITE);

        // Building the grid UI
        add(new JLabel(" Enter Number 1:", SwingConstants.LEFT));
        add(txtNum1);
        add(new JLabel(" Enter Number 2:", SwingConstants.LEFT));
        add(txtNum2);
        add(new JLabel(" Choose Operation:", SwingConstants.LEFT));
        add(comboOp);
        add(new JLabel("")); // Empty spacer
        add(btnCalculate);
        add(new JLabel(" Status:", SwingConstants.LEFT));
        add(lblResult);

        // Button action event
        btnCalculate.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                processCalculation();
            }
        });
    }

    private void processCalculation() {
        try {
            // Get inputs from fields
            int number1 = Integer.parseInt(txtNum1.getText());
            int number2 = Integer.parseInt(txtNum2.getText());
            char operation = comboOp.getSelectedItem().toString().charAt(0);
            int result = 0;
            String message = "";

            // Original calculation logic
            switch (operation) {
                case '+':
                    result = number1 + number2;
                    message = "Sum is: " + result;
                    break;
                case '-':
                    result = number1 - number2;
                    message = "Difference is: " + result;
                    break;
                case '*':
                    result = number1 * number2;
                    message = "Product is: " + result;
                    break;
                case '/':
                    if (number2 == 0) {
                        lblResult.setText("Error: Div by 0");
                        return;
                    }
                    result = number1 / number2;
                    message = "Division is: " + result;
                    break;
                case '%':
                    result = number1 % number2;
                    message = "Modulus is: " + result;
                    break;
            }

            // Update UI with result
            lblResult.setText(message);

            // Your original File Writing Logic
            java.io.File dir = new java.io.File("storage");
            if (!dir.exists()) dir.mkdirs(); // Creates storage folder if missing

            FileWriter fw = new FileWriter("storage/calculator.txt", true);
            PrintWriter pw = new PrintWriter(fw);
            
            pw.println(number1 + "" + operation + "" + number2 + "=" + result);
            
            fw.close();
            pw.flush();
            pw.close();

        } catch (NumberFormatException ex) {
            lblResult.setText("Error: Enter valid integers");
        } catch (IOException ex) {
            lblResult.setText("Error: Cannot write to file");
        }
    }

    public static void main(String[] args) {
        // Runs the window application safely on the UI event thread
        SwingUtilities.invokeLater(() -> {
            new CalculatorGUI().setVisible(true);
        });
    }
}
