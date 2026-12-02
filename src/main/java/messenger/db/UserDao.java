package messenger.db;

import messenger.exception.UsernameTakenException;
import messenger.model.User;

import java.sql.*;

public class UserDao {
    private Database db;

    public UserDao(Database db) {
        this.db = db;
    }

    public User register(String username, String password) throws SQLException, UsernameTakenException{
        try(Connection con= db.getConnection();
        PreparedStatement ps=con.prepareStatement("INSERT INTO users (username, password) VALUES (?, ?)")) {

            ps.setString(1, username);
            ps.setString(2, password);
            ps.executeUpdate();
        }
        catch (SQLIntegrityConstraintViolationException e){
            throw new UsernameTakenException(username);
        }

        return findByUsername(username);

    }

    public User findByUsername(String username) throws SQLException{
        Connection con=db.getConnection();
        PreparedStatement ps=con.prepareStatement("SELECT * FROM users WHERE username = ?");
        ps.setString(1, username);
        ResultSet rs=ps.executeQuery();
        if(rs.next()) {
            return new User(
                    rs.getInt("id"),
                    rs.getString("username"),
                    rs.getString("password"),
                    rs.getTimestamp("created_at").toLocalDateTime());
        }
        con.close();
        return null;
    }

    public User findById(int id) throws SQLException{
        Connection con=db.getConnection();
        PreparedStatement ps=con.prepareStatement("SELECT * FROM users WHERE id = ?");
        ps.setInt(1, id);
        ResultSet rs=ps.executeQuery();
        if(rs.next()) {
            return new User(
                    rs.getInt("id"),
                    rs.getString("username"),
                    rs.getString("password"),
                    rs.getTimestamp("created_at").toLocalDateTime());
        }
        con.close();
        return null;

    }

    public User checkLogin(String username, String password) throws SQLException{
        User user=findByUsername(username);
        if (user != null && user.getPassword().equals(password)){
            return user;
        }
        return null;
    }
}
