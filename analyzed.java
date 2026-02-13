import java.util.Scanner;
import java.util.InputMismatchException;
/*
aрифметические +
логические +
сравнение +
присваивание +
условные(if switch) +
inc dec +
тернарник +
цикл(for while do-while for-each) +
массив +
in out +
исключения +
*/

public class analyzed {
    
    private static int[][] matrixA;
    private static int[][] matrixB;
    private static int[][] result;
    private static int rows, cols;
    
    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        System.out.print("Введите количество строк: ");
        rows = getValidInt(input);
        System.out.print("Введите количество столбцов: ");
        cols = getValidInt(input);
        
        matrixA = new int[rows][cols];
        matrixB = new int[rows][cols];
        result = new int[rows][cols];
        
        System.out.println("\nВведите первую матрицу:");
        inputMatrix(matrixA, input);
        System.out.println("\nВведите вторую матрицу:");
        inputMatrix(matrixB, input);
        
        int choice;
        do {
            System.out.println("1. Сложение");
            System.out.println("2. Вычитание");
            System.out.println("3. Умножение");
            System.out.println("0. Выход");
            System.out.print("Выберите операцию: ");
            
            try {
                choice = input.nextInt();
                
                switch (choice) {
                    case 1:
                        addMatrices();
                        printResult("Результат сложения:");
                        break;
                    case 2:
                        subtractMatrices();
                        printResult("Результат вычитания:");
                        break;
                    case 3:
                        multiplyMatrices();
                        printResult("Результат умножения:");
                        break;
                    case 0:
                        System.out.println("Программа завершена.");
                        break;
                    default:
                        System.out.println("Ошибка: неверный выбор!");
                }
            } catch (InputMismatchException e) {
                System.out.println("Ошибка: введите число!");
                input.next();
                choice = -1;
            }
        } while (choice != 0);
        
        input.close();
    }
    
    private static int getValidInt(Scanner sc) {
        while (!sc.hasNextInt()) {
            String input = sc.next();
            System.out.print((input.matches("[a-zA-Z]+")) ? 
                "Ошибка! Вы ввели букву. Введите число: " : 
                "Ошибка! Введите целое число: ");
        }
        return sc.nextInt();
    }
    
    private static void inputMatrix(int[][] matrix, Scanner sc) {
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                System.out.printf("[%d][%d]: ", i, j);
                matrix[i][j] = getValidInt(sc);
            }
        }
    }
    
    private static void addMatrices() {
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                result[i][j] = matrixA[i][j] + matrixB[i][j];
            }
        }
    }
    
    private static void subtractMatrices() {
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                result[i][j] = matrixA[i][j] - matrixB[i][j];
            }
        }
    }
    
    private static void multiplyMatrices() {
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                result[i][j] = matrixA[i][j] * matrixB[i][j];
            }
        }
    }
    
    private static void printResult(String message) {
        System.out.println("\n" + message);
        for (int i = 0; i < rows; i++) {
            System.out.print("| ");
            for (int j = 0; j < cols; j++) {
                System.out.printf("%4d ", result[i][j]);
            }
            System.out.println("|");
        }
    }
}