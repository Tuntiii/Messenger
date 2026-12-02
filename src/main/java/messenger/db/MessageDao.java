package messenger.db;

import com.mysql.cj.protocol.Resultset;
import messenger.model.Message;

import javax.xml.transform.Result;
import java.sql.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MessageDao {
    private Database db;

    public MessageDao(Database db) {
        this.db = db;
    }

    public Message saveRoomMessage(int senderId, int roomId, String text) throws SQLException{
        Connection con=db.getConnection();
        PreparedStatement ps=con.prepareStatement("INSERT INTO messages (sender_id, room_id, text) VALUES (?,?,?)", Statement.RETURN_GENERATED_KEYS);
        ps.setInt(1, senderId);
        ps.setInt(2, roomId);
        ps.setString(3, text);
        ps.executeUpdate();
        ResultSet keys=ps.getGeneratedKeys();
        keys.next();
        int newId=keys.getInt(1);

        con.close();
        return findById(newId);
    }

    public Message savePrivateMessage(int senderId, int receiverID, String text) throws SQLException{
        Connection con=db.getConnection();
        PreparedStatement ps=con.prepareStatement("INSERT INTO messages (sender_id, receiver_id, text) VALUES (?,?,?)", Statement.RETURN_GENERATED_KEYS);
        ps.setInt(1, senderId);
        ps.setInt(2, receiverID);
        ps.setString(3, text);
        ps.executeUpdate();
        ResultSet keys=ps.getGeneratedKeys();
        keys.next();
        int newId=keys.getInt(1);

        con.close();
        return findById(newId);
    }

    public Message findById(int id) throws SQLException{
        Connection con=db.getConnection();
        PreparedStatement ps=con.prepareStatement("SELECT * FROM messages m JOIN users u ON u.id=m.sender_id WHERE m.id=?");
        ps.setInt(1, id);
        ResultSet rs=ps.executeQuery();
        if(rs.next()){
            return new Message(
                    rs.getInt("id"),
                    rs.getInt("sender_id"),
                    rs.getString("username"),
                    rs.getObject("room_id", Integer.class),
                    rs.getObject("receiver_id", Integer.class),
                    rs.getString("text"),
                    rs.getTimestamp("sent_at").toLocalDateTime());
        }
        con.close();
        return null;
    }

    public List<Message> findLastInRoom(int roomId, int limit) throws SQLException{
        List<Message> messages=new ArrayList<>();

        Connection con=db.getConnection();
        PreparedStatement ps=con.prepareStatement("SELECT * FROM messages m join users u ON u.id=m.sender_id WHERE m.room_id = ? ORDER BY m.id DESC LIMIT ?");
        ps.setInt(1, roomId);
        ps.setInt(2, limit);
        ResultSet rs=ps.executeQuery();
        while(rs.next()){
            messages.add(new Message(
                    rs.getInt("id"),
                    rs.getInt("sender_id"),
                    rs.getString("username"),
                    rs.getObject("room_id", Integer.class),
                    rs.getObject("receiver_id", Integer.class),
                    rs.getString("text"),
                    rs.getTimestamp("sent_at").toLocalDateTime()));
        }
        Collections.reverse(messages);
        return messages;
    }

    public int count() throws SQLException{
        Connection con=db.getConnection();
        PreparedStatement ps=con.prepareStatement("SELECT COUNT(*) FROM messages");
        ResultSet rs=ps.executeQuery();
        rs.next();
        return rs.getInt(1);

    }
}
