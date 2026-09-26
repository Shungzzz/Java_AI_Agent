package org.start_up.repository;
import org.start_up.model.Customer;


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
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

    public List<Customer> search(String status, String email){

        StringBuilder sql= new StringBuilder("""
                SELECT
                    customer_id,
                    first_name,
                    last_name,
                    email,
                    stats
                FROM customers
                WHERE 1 = 1
                """);

        List<Object> para= new ArrayList<>();

        if (status != null && !status.isBlank()){
            sql.append("""
                    AND stats= ?
                    """);
            para.add(status);
        }

        if (email != null && !email.isBlank()){
            sql.append("""
                    AND email= ?
                    """);
            para.add(email);
        }

        sql.append("""
                LIMIT 50
                """);

        List<Customer> customers= new ArrayList<>();

        try (
                Connection connection= DriverManager.getConnection(
                        databaseUrl,
                        databaseUser,
                        databasePassword
                );
                PreparedStatement statement= connection.prepareStatement(sql.toString())
        ) {
            for (int i = 0; i < para.size(); i++){
                statement.setObject(
                        i + 1,
                        para.get(i)
                );
            }

            try (ResultSet resultSet= statement.executeQuery()){

                while (resultSet.next()){

                    Customer customer= new Customer(
                                                resultSet.getInt("customer_id"),
                                                resultSet.getString("first_name"),
                                                resultSet.getString("last_name"),
                                                resultSet.getString("email"),
                                                resultSet.getString("stats")
                                                );

                    customers.add(customer);
                }
            }
        }

        catch (SQLException e) {
                throw new RuntimeException("Failed to search customers",e);
        }

        return customers;
    }
}
