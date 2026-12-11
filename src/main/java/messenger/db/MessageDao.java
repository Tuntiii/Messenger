package messenger.db;

import messenger.model.Message;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MessageDao {
    private final Database db;

    public MessageDao(Database db) {
        this.db = db;
    }

    public Message saveRoomMessage(int senderId, int roomId, String text) throws SQLException {
        String sql = "INSERT INTO messages (sender_id, room_id, text) VALUES (?, ?, ?)";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, senderId);
            ps.setInt(2, roomId);
            ps.setString(3, text);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int newId = keys.getInt(1);
                    return findById(newId);
                }
            }
        }
        throw new SQLException("Failed to retrieve generated id for room message");
    }

    public Message savePrivateMessage(int senderId, int receiverId, String text) throws SQLException {
        String sql = "INSERT INTO messages (sender_id, receiver_id, text) VALUES (?, ?, ?)";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, senderId);
            ps.setInt(2, receiverId);
            ps.setString(3, text);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int newId = keys.getInt(1);
                    return findById(newId);
                }
            }
        }
        throw new SQLException("Failed to retrieve generated id for private message");
    }

    public Message findById(int id) throws SQLException {
        String sql = "SELECT m.*, u.username FROM messages m JOIN users u ON u.id = m.sender_id WHERE m.id = ?";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapMessage(rs);
                }
            }
        }
        return null;
    }

    public List<Message> findLastInRoom(int roomId, int limit) throws SQLException {
        List<Message> messages = new ArrayList<>();
        String sql = "SELECT m.*, u.username FROM messages m JOIN users u ON u.id = m.sender_id "
                + "WHERE m.room_id = ? ORDER BY m.id DESC LIMIT ?";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    messages.add(mapMessage(rs));
                }
            }
        }
        Collections.reverse(messages);
        return messages;
    }

    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM messages";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private Message mapMessage(ResultSet rs) throws SQLException {
        Timestamp sentAt = rs.getTimestamp("sent_at");
        return new Message(
                rs.getInt("id"),
                rs.getInt("sender_id"),
                rs.getString("username"),
                rs.getObject("room_id", Integer.class),
                rs.getObject("receiver_id", Integer.class),
                rs.getString("text"),
                sentAt != null ? sentAt.toLocalDateTime() : null
        );
    }
}