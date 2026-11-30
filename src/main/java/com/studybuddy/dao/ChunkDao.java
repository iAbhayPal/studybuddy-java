package com.studybuddy.dao;

import com.studybuddy.model.Chunk;
import com.studybuddy.util.DBConnection;
import com.studybuddy.util.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Data access for the {@code chunks} table. */
public class ChunkDao {

    /** Saves all chunks of one document in a single transaction. */
    public void insertAll(int docId, List<Chunk> chunks) {
        String sql = "INSERT INTO chunks(doc_id, page, text) VALUES (?, ?, ?)";
        try (Connection c = DBConnection.get()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (Chunk ch : chunks) {
                    ps.setInt(1, docId);
                    ps.setInt(2, ch.page());
                    ps.setString(3, ch.text());
                    ps.addBatch();
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save chunks", e);
        }
    }

    /** Loads every chunk with its document name (used to build the search index). */
    public List<Chunk> findAll() {
        String sql = "SELECT c.id, c.doc_id, d.name, c.page, c.text "
                + "FROM chunks c JOIN documents d ON d.id = c.doc_id ORDER BY c.id";
        List<Chunk> out = new ArrayList<>();
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Chunk(rs.getInt("id"), rs.getInt("doc_id"), rs.getString("name"),
                        rs.getInt("page"), rs.getString("text")));
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load chunks", e);
        }
    }
}
