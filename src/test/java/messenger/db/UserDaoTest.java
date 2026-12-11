package messenger.db;
import messenger.exception.UsernameTakenException;
import messenger.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

public class UserDaoTest {
    private Database db;
    private UserDao userDao;

    @BeforeEach
    void open() throws SQLException{
        db=new Database("jdbc:mysql://localhost:3306/messenger_test", "root", "giorgi123");

        try (Connection con = db.getConnection();
             Statement st = con.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }

        userDao=new UserDao(db);

    }

    @Test
    void registerReturnsUserWithId() throws Exception{
        User user=userDao.register("giorgi", "1234");

        assertTrue(user.getId() > 0);
        assertEquals("giorgi", user.getUsername());

    }

    @Test
    void registeringSameNameTwiceThrows() throws Exception{
        userDao.register("giorgi", "1234");

        assertThrows(UsernameTakenException.class, () -> userDao.register("giorgi", "5678"));
    }

    @Test
    void findByUsernameOfUnknownNameIsNull() throws Exception{
        assertNull(userDao.findByUsername("nobody"));
    }

    @Test
    void checkLoginWithRightPassword() throws Exception{
        userDao.register("giorgi", "1234");

        assertNotNull(userDao.checkLogin("giorgi", "1234"));
    }

    @Test
    void checkLoginWithWrongPassword() throws Exception{
        userDao.register("giorgi", "1234");

        assertNull(userDao.checkLogin("giorgi", "12345"));
    }

}
