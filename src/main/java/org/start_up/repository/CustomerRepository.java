package org.start_up.repository;
import org.start_up.model.Customer;


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class CustomerRepository {

    private final String databaseUrl;
    private final String databaseUser;
    private final String databasePassword;

    public CustomerRepository(String databaseUrl, String databaseUser, String databasePassword) {
        this.databaseUrl = databaseUrl;
        this.databaseUser = databaseUser;
        this.databasePassword = databasePassword;
    }

    public Optional<Customer> findById(int customerId){

        String sql= """
                SELECT
                    customer_id,
                    first_name,
                    last_name,
                    email,
                    stats
                FROM customers
                WHERE customer_id = ?               
                """;
        try (
                Connection connect= DriverManager.getConnection(
                        databaseUrl,
                        databaseUser,
                        databasePassword
                );

                PreparedStatement statement= connect.prepareStatement(sql)
        ){
            statement.setInt(1,customerId);
            try (
                    ResultSet results =
                            statement.executeQuery()
            ){
                if (!results.next()){
                    return  Optional.empty();
                }

                Customer customer= new Customer(
                        results.getInt("customer_id"),
                        results.getString("first_name"),
                        results.getString("last_name"),
                        results.getString("email"),
                        results.getString("stats")
                );

                return Optional.of(customer);
            }
        }catch (SQLException e){

            throw new RuntimeException("Failed to look up customer" + customerId, e);

        }
    }
}
