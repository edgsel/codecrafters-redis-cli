import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        int sum = 0;

        for(int i = 0; scanner.hasNextInt(); i++) {
            int input = scanner.nextInt();

            if (input % 6 == 0) {
                sum += input;
            }
        }

        System.out.println(sum);
    }
}
