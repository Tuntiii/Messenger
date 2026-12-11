package messenger.db;

import messenger.model.Room;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class RoomDao {
    private final Database db;

    public RoomDao(Database db) {
        this.db = db;
    }

    public Room findByName(String name) throws SQLException {
        String sql = "SELECT * FROM rooms WHERE name = ?";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRoom(rs);
                }
            }
        }
        return null;
    }

    public Room create(String name) throws SQLException {
        String sql = "INSERT INTO rooms (name) VALUES (?)";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.executeUpdate();
        }
        return findByName(name);
    }

    public Room findOrCreate(String name) throws SQLException {
        Room room = findByName(name);
        if (room == null) {
            room = create(name);
        }
        return room;
    }

    public List<Room> findAll() throws SQLException {
        List<Room> rooms = new ArrayList<>();
        String sql = "SELECT * FROM rooms ORDER BY name ASC";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rooms.add(mapRoom(rs));
            }
        }
        return rooms;
    }

    private Room mapRoom(ResultSet rs) throws SQLException {
        Timestamp createdAt = rs.getTimestamp("created_at");
        return new Room(
                rs.getInt("id"),
                rs.getString("name"),
                createdAt != null ? createdAt.toLocalDateTime() : null
        );
    }
}