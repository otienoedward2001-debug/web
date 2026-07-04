

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Scanner;

public class calculator {

    //handles writting of the file
    public static void main(String[] args) throws IOException {
        
        int number1, number2;
        char operation;

        do{

            
        try (Scanner input = new Scanner(System.in)) {
            //Set upp the file writters
            FileWriter fw = new FileWriter("storage/calculator.txt", true);
            PrintWriter pw = new PrintWriter(fw);

            System.out.print("Enter number 1 (or -1 to exit): ");
                number1 = input.nextInt();
                if (number1 == -1) break; // Added an exit condition
            
            System.out.print("Enter number 2 :");
            number2 = input.nextInt();

            System.out.print("Choose operation :");
            operation = input.next().charAt(0);
            
            switch (operation) {
                case '+':
                    int sum = number1 + number2;
                    System.out.println("Sum is :" + sum);
                    pw.println(number1 + "+" + number2 + "=" + sum);
                break;

                case '-':
                    int difference = number1 - number2;
                    System.out.println("Difference is :" + difference);
                break;

                case '*':
                    int product = number1 * number2;
                    System.out.println("Product is :" + product);
                break;

                case '/':
                    int division = number1 / number2;
                    System.out.println("Division is :" + division);
                break;

                case '%':
                    int Modulus = number1 % number2;
                    System.out.println("Modulus is :" + Modulus);
                break;

                default:
                    System.out.println("Invalid operation");

            }

            //Forces the data save to the txt file
            fw.close();
            pw.flush();
            pw.close();
        }

        }while(true);
    }
}