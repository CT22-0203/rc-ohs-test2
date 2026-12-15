package com.rocs.rc.ohs.data.dao.person.impl;

import com.rocs.rc.ohs.app.model.person.Person;
import com.rocs.rc.ohs.data.connection.ConnectionHelper;
import com.rocs.rc.ohs.data.dao.person.PersonDao;
import com.rocs.rc.ohs.data.utils.QueryConstants;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of {@link PersonDao}.
 */
public class PersonDaoImpl implements PersonDao {

    @Override
    public List<Person> findPatientsByName(String firstName,
                                           String lastName) {
        List<Person> persons = new ArrayList<>();
        try (Connection connection = ConnectionHelper.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     QueryConstants.FIND_PERSON_BY_NAME_STATEMENT)) {
            statement.setString(1, firstName);
            statement.setString(2, lastName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Person person = new Person();
                    person.setId(resultSet.getString("id"));
                    person.setFirstName(resultSet.getString("first_name"));
                    person.setMiddleName(resultSet.getString("middle_name"));
                    person.setLastName(resultSet.getString("last_name"));
                    persons.add(person);
                }
            }
        } catch (SQLException ex) {
            System.out.println(
                    "Could not find the patient: " + ex.getMessage());
        }
        return persons;
    }
}
