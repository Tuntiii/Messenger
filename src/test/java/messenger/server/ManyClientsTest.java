package messenger.server;

import messenger.db.Database;
import messenger.db.MessageDao;
import messenger.db.UserDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ManyClientsTest {

    @BeforeEach
    void setUp() throws Exception {
        Database db = new Database("jdbc:mysql://localhost:3306/messenger_test", "root", "giorgi123");
        try (Connection conn = db.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM messages");
            stmt.executeUpdate("DELETE FROM users");
            stmt.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
    }

    @Test
    void tenClientsEachSendOneHundredMessages() throws Exception {
        Database db = new Database("jdbc:mysql://localhost:3306/messenger_test", "root", "giorgi123");
        MessageDao messageDao = new MessageDao(db);
        UserDao userDao = new UserDao(db);

        Thread serverThread = new Thread(() -> {
            try {
                new ChatServer(5555, db).start();
            } catch (IOException ignored) {
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(300);

        for (int i = 0; i < 10; i++) {
            userDao.register("user" + i, "1234");
        }

        List<ClientConnection> clients = new ArrayList<>();
        ExecutorService readers = Executors.newFixedThreadPool(10);
        ExecutorService senders = Executors.newFixedThreadPool(10);
        try {
            for (int i = 0; i < 10; i++) {
                ClientConnection client = new ClientConnection();
                client.open("localhost", 5555);
                client.out.println("LOGIN user" + i + " 1234");
                client.in.readLine();
                clients.add(client);
            }

            Thread.sleep(200);
            for (ClientConnection client : clients) {
                client.socket.setSoTimeout(100);
                try {
                    while (client.in.readLine() != null) {
                    }
                } catch (IOException ignored) {
                } finally {
                    client.socket.setSoTimeout(0);
                }
            }

            List<Future<Integer>> readFutures = new ArrayList<>();
            for (int i = 0; i < clients.size(); i++) {
                final int clientIdx = i;
                final ClientConnection client = clients.get(i);
                readFutures.add(readers.submit(() -> {
                    int msgCount = 0;
                    while (msgCount < 1000) {
                        String line = client.in.readLine();
                        if (line == null) {
                            throw new AssertionError("Client " + clientIdx + " disconnected with only " + msgCount + " messages");
                        }
                        if (line.startsWith("MSG ")) {
                            msgCount++;
                        } else if (line.startsWith("ERROR ")) {
                            throw new AssertionError("Client " + clientIdx + " received error: " + line);
                        }
                    }
                    return msgCount;
                }));
            }

            List<Callable<Void>> tasks = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                final ClientConnection client = clients.get(i);
                final int clientIdx = i;
                tasks.add(() -> {
                    for (int m = 0; m < 100; m++) {
                        client.out.println("MSG hello from " + clientIdx + " #" + m);
                    }
                    return null;
                });
            }
            senders.invokeAll(tasks);
            senders.shutdown();
            assertTrue(senders.awaitTermination(5, TimeUnit.SECONDS));

            for (Future<Integer> future : readFutures) {
                assertEquals(1000, future.get(10, TimeUnit.SECONDS));
            }

            assertEquals(1000, messageDao.count());
        } finally {
            senders.shutdownNow();
            readers.shutdownNow();
            for (ClientConnection client : clients) {
                client.close();
            }
        }
    }

    private static class ClientConnection {
        Socket socket;
        BufferedReader in;
        PrintWriter out;

        void open(String host, int port) throws IOException {
            socket = new Socket(host, port);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
        }

        void close() {
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
        }
    }
}