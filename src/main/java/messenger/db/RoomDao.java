package messenger.db;

import messenger.model.Room;
import messenger.model.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RoomDao {
    private Database db;

    public RoomDao(Database db) {
        this.db = db;
    }

    public Room findByName(String name) throws SQLException {
        Connection con=db.getConnection();
        PreparedStatement ps=con.prepareStatement("SELECT * FROM rooms WHERE name = ?");
        ps.setString(1, name);
        ResultSet rs=ps.executeQuery();
        if(rs.next()) {
            return new Room(
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getTimestamp("created_at").toLocalDateTime());
        }
        con.close();
        return null;
    }

    public Room create(String name) throws SQLException{
        Connection con=db.getConnection();
        PreparedStatement ps=con.prepareStatement("INSERT INTO rooms (name) VALUES (?)");
        ps.setString(1, name);
        ps.executeUpdate();
        con.close();
        return findByName(name);
    }

    public Room findOrCreate(String name) throws SQLException{
        Room room=findByName(name);
        if (room == null){
            room=create(name);
        }

        return room;
    }

    public List<Room> findAll() throws SQLException{
        Connection con=db.getConnection();
        PreparedStatement ps=con.prepareStatement("SELECT * FROM rooms ORDER BY name");
        List<Room> rooms = new ArrayList<>();
        ResultSet rs = ps.executeQuery();
        while (rs.next()){
            rooms.add(new Room(
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getTimestamp("created_at").toLocalDateTime()));
        }
        con.close();
        return rooms;
    }

}
