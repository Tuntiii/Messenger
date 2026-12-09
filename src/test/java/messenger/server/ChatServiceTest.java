package messenger.server;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ChatServiceTest {

    private static class FakeRecipient implements Recipient {
        private String username;
        private String room;
        List<String> received = new ArrayList<>();

        FakeRecipient(String username, String room) {
            this.username = username;
            this.room = room;
        }

        public String getUsername() { return username; }
        public String getCurrentRoom() { return room; }
        public void send(String line) { received.add(line); }
    }

    private ChatService chat;

    @BeforeEach
    void setUp() {
        chat = new ChatService();
    }

    @Test
    void addingSameUsernameTwiceReturnsFalse() {
        assertTrue(chat.addOnline(new FakeRecipient("giorgi", "general")));
        assertFalse(chat.addOnline(new FakeRecipient("giorgi", "general")));
    }

    @Test
    void broadcastReachesOnlyThatRoomAndSkipsExcluded() {
        FakeRecipient giorgi = new FakeRecipient("giorgi", "general");
        FakeRecipient gio = new FakeRecipient("gio", "general");
        FakeRecipient nino = new FakeRecipient("nino", "games");
        chat.addOnline(giorgi);
        chat.addOnline(gio);
        chat.addOnline(nino);

        chat.broadcastToRoom("general", "hello", "giorgi");

        assertTrue(giorgi.received.isEmpty());
        assertEquals(List.of("hello"), gio.received);
        assertTrue(nino.received.isEmpty());
    }

    @Test
    void broadcastWithNullExceptionReachesEveryoneInRoom() {
        FakeRecipient giorgi = new FakeRecipient("giorgi", "general");
        FakeRecipient gio = new FakeRecipient("gio", "general");
        chat.addOnline(giorgi);
        chat.addOnline(gio);

        chat.broadcastToRoom("general", "hi all", null);

        assertEquals(List.of("hi all"), giorgi.received);
        assertEquals(List.of("hi all"), gio.received);
    }

    @Test
    void sendPrivateToOfflineUserReturnsFalse() {
        assertFalse(chat.sendPrivate("offline", "private"));
    }

    @Test
    void sendPrivateToOnlineUserDelivers() {
        FakeRecipient nino = new FakeRecipient("nino", "games");
        chat.addOnline(nino);

        assertTrue(chat.sendPrivate("nino", "psst"));
        assertEquals(List.of("psst"), nino.received);
    }

    @Test
    void onlineUsersIsSortedAndIsACopy() {
        chat.addOnline(new FakeRecipient("nino", "games"));
        chat.addOnline(new FakeRecipient("gio", "general"));
        chat.addOnline(new FakeRecipient("giorgi", "general"));

        List<String> users = chat.onlineUsers();
        assertEquals(List.of("gio (general)", "giorgi (general)", "nino (games)"), users);

        users.clear();
        assertEquals(3, chat.onlineUsers().size());
    }

    @Test
    void countInRoomCountsOnlyThatRoom() {
        chat.addOnline(new FakeRecipient("giorgi", "general"));
        chat.addOnline(new FakeRecipient("gio", "general"));
        chat.addOnline(new FakeRecipient("nino", "games"));

        assertEquals(2, chat.countInRoom("general"));
        assertEquals(1, chat.countInRoom("games"));
    }
}
