package com.studybuddy.dao;

import com.studybuddy.model.Document;
import com.studybuddy.util.DBConnection;
import com.studybuddy.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Data access for the {@code documents} table. */
public class DocumentDao {

    /** Inserts a document and returns its generated id. */
    public int insert(String name) {
        String sql = "INSERT INTO documents(name) VALUES (?)";
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not insert document", e);
        }
    }

    /** Lists all documents (newest first) with their chunk counts. */
    public List<Document> findAll() {
        String sql = "SELECT d.id, d.name, d.uploaded_at, COUNT(c.id) AS chunk_count "
                + "FROM documents d LEFT JOIN chunks c ON c.doc_id = d.id "
                + "GROUP BY d.id ORDER BY d.id DESC";
        List<Document> out = new ArrayList<>();
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Document(rs.getInt("id"), rs.getString("name"),
                        rs.getString("uploaded_at"), rs.getInt("chunk_count")));
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("Could not list documents", e);
        }
    }

    /** Deletes a document; its chunks go with it (ON DELETE CASCADE). */
    public boolean delete(int id) {
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM documents WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete document", e);
        }
    }
}
