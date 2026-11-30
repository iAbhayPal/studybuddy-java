package com.studybuddy.dao;

import com.studybuddy.model.ChatMessage;
import com.studybuddy.util.DBConnection;
import com.studybuddy.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Data access for the {@code chat_history} table. */
public class ChatDao {

    /** Appends one message to a session's history. */
    public void save(String sessionId, String role, String content) {
        String sql = "INSERT INTO chat_history(session_id, role, content) VALUES (?, ?, ?)";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, sessionId);
            ps.setString(2, role);
            ps.setString(3, content);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save chat message", e);
        }
    }

    /** Returns the last {@code limit} messages of a session, oldest first. */
    public List<ChatMessage> recent(String sessionId, int limit) {
        String sql = "SELECT role, content FROM ("
                + "SELECT id, role, content FROM chat_history WHERE session_id = ? ORDER BY id DESC LIMIT ?"
                + ") ORDER BY id ASC";
        List<ChatMessage> out = new ArrayList<>();
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, sessionId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new ChatMessage(rs.getString("role"), rs.getString("content")));
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load chat history", e);
        }
    }

    /** Deletes a session's history ("New chat"). */
    public void clear(String sessionId) {
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM chat_history WHERE session_id = ?")) {
            ps.setString(1, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not clear chat history", e);
        }
    }
}
