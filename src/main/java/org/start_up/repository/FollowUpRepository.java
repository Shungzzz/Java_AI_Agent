package org.start_up.repository;

import org.start_up.model.AttentionSeverity;
import org.start_up.model.FollowUpStatus;
import org.start_up.model.FollowUpTask;
import org.start_up.model.RecommenedAction;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FollowUpRepository {

    private final String databaseUrl;
    private final String databaseUser;
    private final String databasePassword;

    public FollowUpRepository(String databaseUrl, String databaseUser, String databasePassword) {
        this.databaseUrl = databaseUrl;
        this.databaseUser = databaseUser;
        this.databasePassword = databasePassword;
    }

    public FollowUpTask create(long customerId, String reason, AttentionSeverity serverity, RecommenedAction action){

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
            statement.setLong(1, customerId);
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

    public List<FollowUpTask> findByStatus(FollowUpStatus status){

        String sql= """
                    SELECT
                        task_id,
                        customer_id,
                        reason,
                        severity,
                        recommended_action,
                        stats
                    FROM follow_up_tasks
                    WHERE stats = ?
                    ORDER BY task_id DESC
                """;

        List<FollowUpTask> tasks= new ArrayList<>();

        try(
                Connection connection= DriverManager.getConnection(
                        databaseUrl,
                        databaseUser,
                        databasePassword
                );

                PreparedStatement statement= connection.prepareStatement(sql)
        ){

            statement.setString(1, status.name());

            try (ResultSet resultSet= statement.executeQuery()){
                while (resultSet.next()){
                    tasks.add(mapFollowUpTask(resultSet));
                }
            }
        }catch (SQLException e){
            throw new RuntimeException(
                    "Failed to retrieve follow-up tasks "
                    + "with status "
                    + status,
                    e
            );
        }

        return tasks;
    }

    public List<FollowUpTask> findAll(){

        String sql= """
                    SELECT
                        task_id,
                        customer_id,
                        reason,
                        severity,
                        recommended_action,
                        stats
                    FROM follow_up_tasks
                    ORDER BY task_id DESC
                """;

        List<FollowUpTask> tasks= new ArrayList<>();

        try(
                Connection connection= DriverManager.getConnection(
                        databaseUrl,
                        databaseUser,
                        databasePassword
                );

                PreparedStatement statement= connection.prepareStatement(sql);
                ResultSet resultSet= statement.executeQuery()
                ){

                while (resultSet.next()){
                    tasks.add(mapFollowUpTask(resultSet));
                }
        }catch (SQLException e){
            throw new RuntimeException("Failed to retrive follow-up tasks.", e);
        }

        return tasks;
    }

    private FollowUpTask mapFollowUpTask(ResultSet resultSet) throws SQLException {

        return new FollowUpTask(
                resultSet.getInt("task_id"),
                resultSet.getLong("customer_id"),
                resultSet.getString("reason"),
                AttentionSeverity.valueOf(resultSet.getString("severity")),
                RecommenedAction.valueOf(resultSet.getString("recommended_action")),
                FollowUpStatus.valueOf(resultSet.getString("stats"))
        );
    }
}
