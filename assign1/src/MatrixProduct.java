import java.util.Scanner;

public class MatrixProduct {

    public static void onMult(int m_ar, int m_br) {
        double[] A = new double[m_ar * m_ar];
        double[] B = new double[m_br * m_br];
        double[] C = new double[m_ar * m_ar];

        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_ar; j++) {
                A[i * m_ar + j] = 1.0;
            }
        }

        for (int i = 0; i < m_br; i++) {
            for (int j = 0; j < m_br; j++) {
                B[i * m_br + j] = (double) (i + 1);
            }
        }

        // Start time measurement
        long start = System.nanoTime();

        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_br; j++) {
                double temp = 0.0;
                for (int k = 0; k < m_ar; k++) {
                    temp += A[i * m_ar + k] * B[k * m_br + j];
                }
                C[i * m_ar + j] = temp;
            }
        }

        // End time measurement
        long end = System.nanoTime();
        double elapsedSeconds = (end - start) / 1e9;
        System.out.printf("\nTime: %.3f seconds\n", elapsedSeconds);

        // display 10 elements of the result matrix to verify correctness
        System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, m_br); j++) {
            System.out.print(C[j] + " ");
        }
        System.out.println();
    }

    public static void onMultLine(int m_ar, int m_br) {
        double[] A = new double[m_ar * m_ar];
        double[] B = new double[m_br * m_br];
        double[] C = new double[m_ar * m_ar];

        // Initialize matrices
        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_ar; j++) {
                A[i * m_ar + j] = (double)1.0;
            }
        }

        for (int i = 0; i < m_br; i++) {
            for (int j = 0; j < m_br; j++) {
                B[i * m_br + j] = (double) (i + 1);
            }
        }

        // Initialize result matrix to zero
        for (int i = 0; i < m_br; i++) {
            for (int j = 0; j < m_br; j++) {
                C[i * m_br + j] = (double)0.0;
            }
        }

        // Start time measurement
        long start = System.nanoTime();

        // Matrix multiplication (optimized row-wise)
        for (int i = 0; i < m_ar; i++) {
            for (int k = 0; k < m_ar; k++) {
                for (int j = 0; j < m_br; j++) {
                    C[i * m_ar + j] += A[i * m_ar + k] * B[k * m_br + j];
                }
            }
        }

        // End time measurement
        long end = System.nanoTime();
        double elapsedSeconds = (end - start) / 1e9;
        System.out.printf("\nTime: %.3f seconds\n", elapsedSeconds);

        // Display 10 elements of the result matrix
        System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, m_br); j++) {
            System.out.print(C[j] + " ");
        }
        System.out.println();
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("\n1. Multiplication");
        System.out.println("2. Line Multiplication");
        // System.out.println("3. Block Multiplication");
        System.out.print("Selection?: ");
        int op = scanner.nextInt();
        System.out.print("Dimensions (lins = cols)?: ");
        int lin = scanner.nextInt();
        int col = lin; // square matrices

        switch (op) {
            case 1:
                onMult(lin, col);
                break;
            case 2:
                onMultLine(lin, col);
                break;
            /* Not needed for now
            case 3:
                System.out.print("Block Size? ");
                int blockSize = scanner.nextInt();
                onMultBlock(lin, col, blockSize);
                break;
            */
            default:
                System.out.println("Invalid option");
                break;
        }
    scanner.close();
    }
}
