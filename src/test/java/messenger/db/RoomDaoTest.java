package messenger.db;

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

public class RoomDaoTest {
    private Database db;
    private RoomDao roomDao;

    @BeforeEach
    void open() throws SQLException {
        db=new Database("jdbc:mysql://localhost:3306/messenger_test", "root", "giorgi123");

        try (Connection con = db.getConnection();
             Statement st = con.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }

        roomDao=new RoomDao(db);
    }

    @Test
    void generalRoomExists() throws Exception {
        assertNotNull(roomDao.findByName("general"));
    }

    @Test
    void findOrCreateTwiceCreatesOnlyOneRoom() throws Exception {
        Room first = roomDao.findOrCreate("java");
        Room second = roomDao.findOrCreate("java");

        assertEquals(first.getId(), second.getId());

        int count = 0;
        for (Room room : roomDao.findAll()) {
            if (room.getName().equals("java")) {
                count++;
            }
        }
        assertEquals(1, count);
    }

    @Test
    void findAllIsSortedByName() throws Exception {
        roomDao.create("zebra");
        roomDao.create("apple");

        List<String> names = new ArrayList<>();
        for (Room room : roomDao.findAll()) {
            names.add(room.getName());
        }

        List<String> sorted = new ArrayList<>(names);
        Collections.sort(sorted);

        assertEquals(sorted, names);
        assertTrue(names.indexOf("apple") < names.indexOf("zebra"));
    }
}

