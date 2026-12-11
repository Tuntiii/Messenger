package messenger.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class ChatClient {

    public static void main(String[] args) {
        Socket socket;
        try {
            socket = new Socket("localhost", 5000);
        } catch (IOException e) {
            System.out.println("Cannot connect to localhost:5000. Is the server running?");
            return;
        }

        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

            Thread listener = new Thread(new ServerListener(in));
            listener.start();

            Scanner keyboard = new Scanner(System.in);
            while (keyboard.hasNextLine()) {
                String line = keyboard.nextLine();
                out.println(line);
                if (line.trim().equalsIgnoreCase("QUIT")) {
                    break;
                }
            }

            listener.join();
            socket.close();
        } catch (IOException | InterruptedException e) {
        }
    }
}