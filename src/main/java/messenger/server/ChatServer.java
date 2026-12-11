package messenger.server;

import messenger.db.Database;
import messenger.db.MessageDao;
import messenger.db.RoomDao;
import messenger.db.UserDao;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class ChatServer {
    private int port;
    private Database db;

    public ChatServer(int port, Database db) {
        this.port = port;
        this.db = db;
    }

    public void start() throws IOException {
        UserDao users = new UserDao(db);
        RoomDao rooms = new RoomDao(db);
        MessageDao messages = new MessageDao(db);
        ChatService chat = new ChatService();

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server started on port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                new Thread(new ClientHandler(socket, chat, users, rooms, messages)).start();
            }
        }
    }

        public static void main (String[] args) throws IOException {
            Database db = new Database("jdbc:mysql://localhost:3306/messenger",
                    "root", "giorgi123");
            new ChatServer(5000, db).start();
        }
    }
