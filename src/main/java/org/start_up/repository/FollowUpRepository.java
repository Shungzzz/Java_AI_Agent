package org.start_up.repository;

import org.start_up.model.AttentionSeverity;
import org.start_up.model.FollowUpStatus;
import org.start_up.model.FollowUpTask;
import org.start_up.model.RecommenedAction;

import java.sql.*;
import java.util.List;
import java.util.Optional;

public class FollowUpRepository {

    private final String databaseUrl;
    private final String databaseUser;
    private final String databasePassword;

    public FollowUpRepository(String databaseUrl, String databaseUser, String databasePassword) {
        this.databaseUrl = databaseUrl;
        this.databaseUser = databaseUser;
        this.databasePassword = databasePassword;
    }

    public FollowUpTask create(int customerId, String reason, AttentionSeverity serverity, RecommenedAction action){

        String sql= """
                INSERT into follow_up_tasks
                    (
                        customer_id,
                        reason,
                        severity,
                        recommended_action,
                        stats
                    )
                VALUES (?, ?, ?, ?, ?)
                """;

        try(
                Connection connection= DriverManager.getConnection(
                        databaseUrl,
                        databaseUser,
                        databasePassword
                );

                PreparedStatement statement= connection.prepareStatement(
                        sql,
                        Statement.RETURN_GENERATED_KEYS
                    )
        ) {
            statement.setInt(1, customerId);
            statement.setString(2, reason);
            statement.setString(3, serverity.name());
            statement.setString(4, action.name());
            statement.setString(5, FollowUpStatus.OPEN.name());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new RuntimeException("Follow-up was created, but no task ID was returned.");
                }

                int taskId = keys.getInt(1);

                return new FollowUpTask(
                        taskId,
                        customerId,
                        reason,
                        serverity,
                        action,
                        FollowUpStatus.OPEN
                );
            }
        }catch (SQLException e){
            throw new RuntimeException(
                    "Failed to create follow-up for customer "+
                            customerId,
                    e
            );
        }
    }

    public List<FollowUpTask> findOpenTasks(){
        return null;
    }

    public Optional<FollowUpTask> findById(int taskId){
        return null;
    }
}
