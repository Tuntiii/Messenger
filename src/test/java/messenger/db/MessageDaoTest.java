package messenger.db;

import messenger.model.Message;
import messenger.model.User;
import messenger.model.Room;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;



public class MessageDaoTest {
    private Database db;
    private UserDao userDao;
    private RoomDao roomDao;
    private MessageDao messageDao;

    @BeforeEach
    void open() throws SQLException {
        db=new Database("jdbc:mysql://localhost:3306/messenger_test", "root", "giorgi123");

        try (Connection con = db.getConnection();
             Statement st = con.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }

        userDao = new UserDao(db);
        roomDao = new RoomDao(db);
        messageDao = new MessageDao(db);
    }

    @Test
    void savedRoomMessageComesBackComplete() throws Exception {
        User giorgi = userDao.register("giorgi", "1234");
        Room room = roomDao.create("java");

        Message message = messageDao.saveRoomMessage(giorgi.getId(), room.getId(), "hey guys");

        assertTrue(message.getId() > 0);
        assertEquals("giorgi", message.getSenderName());
        assertEquals("hey guys", message.getText());
        assertNotNull(message.getSentAt());
        assertEquals(room.getId(), message.getRoomId());
        assertNull(message.getReceiverId());
        assertFalse(message.isPrivate());
    }

    @Test
    void savedPrivateMessageComesBackComplete() throws Exception {
        User giorgi = userDao.register("giorgi", "1234");
        User nino = userDao.register("nino", "1234");

        Message message = messageDao.savePrivateMessage(giorgi.getId(), nino.getId(), "psst");

        assertTrue(message.getId() > 0);
        assertEquals("giorgi", message.getSenderName());
        assertNotNull(message.getSentAt());
        assertEquals(nino.getId(), message.getReceiverId());
        assertNull(message.getRoomId());
        assertTrue(message.isPrivate());
    }

    @Test
    void findLastInRoomReturnsNewest20OldestFirst() throws Exception {
        User giorgi = userDao.register("giorgi", "1234");
        Room room = roomDao.create("java");

        for (int i = 1; i <= 25; i++) {
            messageDao.saveRoomMessage(giorgi.getId(), room.getId(), "msg " + i);
        }

        List<Message> messages = messageDao.findLastInRoom(room.getId(), 20);

        assertEquals(20, messages.size());
        assertEquals("msg 6", messages.get(0).getText());     // oldest of the newest 20
        assertEquals("msg 25", messages.get(19).getText());   // newest, last in the list
    }

    @Test
    void messagesOfAnotherRoomAreNotIncluded() throws Exception {
        User giorgi = userDao.register("giorgi", "1234");
        Room java = roomDao.create("java");
        Room music = roomDao.create("music");

        messageDao.saveRoomMessage(giorgi.getId(), java.getId(), "about java");
        messageDao.saveRoomMessage(giorgi.getId(), music.getId(), "about music");

        List<Message> messages = messageDao.findLastInRoom(java.getId(), 20);

        assertEquals(1, messages.size());
        assertEquals("about java", messages.get(0).getText());
    }
}
